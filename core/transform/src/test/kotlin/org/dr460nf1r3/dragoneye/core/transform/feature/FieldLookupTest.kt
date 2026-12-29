package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.UTC_ZONES
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.junit.Assert.assertEquals
import org.junit.Test

private const val STATES = "gazetteer/usa-states.json"

/**
 * Ported from public/app/features/transformers/lookupGazetteer/fieldLookup.test.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
class FieldLookupTest {
    private val france = """[{"keys": ["FR", "FRA"], "latitude": 46.227638, "longitude": 2.213749, "name": "France"}]"""
    private val states =
        """
        [
            {"id": "AL", "name": "Alabama", "lng": -80.891064, "lat": 12.448457},
            {"id": "AK", "name": "Arkansas", "lng": -100.891064, "lat": 24.448457}
        ]
        """.trimIndent()
    private val zones = UTC_ZONES.copy(tables = mapOf("gazetteer/countries.json" to france, STATES to states))

    @Test
    fun `adds the fields of a country`() {
        val changed = listOf(frameOf(texts("code", "FR"))).lookedUp("""{"lookupField": "code"}""")

        val expected =
            frameOf(
                texts("code", "FR"),
                texts("id", "FR"),
                texts("name", "France"),
                numbers("lng", 2.213749),
                numbers("lat", 46.227638),
            )
        assertEquals(listOf(expected), changed)
    }

    @Test
    fun `the new fields come after the one with the names, and a name without a place has no values`() {
        val places = texts("location", "AL", "AK", "Arizona", null)
        val load = numbers("values", 0, 10, 5, 1)

        val changed =
            listOf(frameOf(places, load))
                .lookedUp("""{"lookupField": "location", "gazetteer": "public/$STATES"}""")

        val expected =
            frameOf(
                places,
                texts("id", "AL", "AK", null, null),
                texts("name", "Alabama", "Arkansas", null, null),
                numbers("lng", -80.891064, -100.891064, null, null),
                numbers("lat", 12.448457, 24.448457, null, null),
                load,
            )
        assertEquals(listOf(expected), changed)
    }

    @Test
    fun `a frame without the field stays as it is`() {
        val frames = listOf(frameOf(numbers("values", 1)))

        assertEquals(frames, frames.lookedUp("""{"lookupField": "code"}"""))
    }

    @Test
    fun `the error names the table that did not load`() {
        val options = """{"lookupField": "code", "gazetteer": "https://example.com/broken.json"}"""

        assertEquals(
            "No table of places in “https://example.com/broken.json”",
            listOf(frameOf(texts("code", "FR"))).problemOf(FIELD, options),
        )
    }

    private fun List<Frame>.lookedUp(options: String) = after(id = FIELD, options = options, zones = zones)

    private companion object {
        const val FIELD = "fieldLookup"
    }
}
