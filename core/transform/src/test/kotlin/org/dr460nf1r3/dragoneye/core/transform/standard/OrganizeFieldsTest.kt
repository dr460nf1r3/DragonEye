package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Runs `organize` with a small table.
 * Ported from packages/grafana-data/src/transformations/transformers/organize.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class OrganizeFieldsTest {
    private val weather =
        listOf(
            frameOf(times("time", 3000, 4000), numbers("temperature", 10.3, 10.4), numbers("humidity", 80, 81)),
        )

    @Test
    fun `orders, removes and renames the fields`() {
        val options =
            """
            {
              "indexByName": {"time": 2, "temperature": 0, "humidity": 1},
              "excludeByName": {"time": true, "humidity": false},
              "renameByName": {"humidity": "renamed_humidity"}
            }
            """.trimIndent()

        val expected =
            frameOf(numbers("temperature", 10.3, 10.4), numbers("humidity", 80, 81).shownAs("renamed_humidity"))
        assertEquals(listOf(expected), weather.after("organize", options))
    }

    @Test
    fun `keeps only the included fields`() {
        val options = """{"excludeByName": {}, "indexByName": {}, "includeByName": {"time": true}}"""

        assertEquals(listOf(frameOf(times("time", 3000, 4000))), weather.after("organize", options))
    }

    @Test
    fun `a field without a place comes last`() {
        val options =
            """
            {
              "indexByName": {"time": 2, "pressure": 0, "humidity": 1},
              "excludeByName": {"humidity": true},
              "renameByName": {"time": "renamed_time"}
            }
            """.trimIndent()

        val expected = frameOf(times("time", 3000, 4000).shownAs("renamed_time"), numbers("temperature", 10.3, 10.4))
        assertEquals(listOf(expected), weather.after("organize", options))
    }

    @Test
    fun `a removed field does not change the names of the others`() {
        val frame = frameOf(numbers("Value", 1), numbers("Value", 2))
        val options = """{"excludeByName": {"Value 1": true}, "renameByName": {"Value 2": "Load"}}"""

        assertEquals(listOf(frameOf(numbers("Value", 2).shownAs("Load"))), listOf(frame).after("organize", options))
    }

    @Test
    fun `without options, the data stays as it is`() {
        assertEquals(weather + frameOf(), (weather + frameOf()).after("organize"))
    }
}
