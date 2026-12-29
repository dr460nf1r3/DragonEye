package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Runs `filterFields` with matchers for types and names.
 * Ported from packages/grafana-data/src/transformations/transformers/filter.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class FilterFieldsTest {
    private val frames =
        listOf(
            frameOf(times("A", 1000), flags("B", listOf(true)), texts("C", "a"), numbers("D", 1)),
            frameOf(times("A", 2000)),
        )

    @Test
    fun `keeps the included fields and drops a frame without one`() {
        assertEquals(listOf(listOf("D")), frames.namesAfter("""{"include": {"id": "numeric"}}"""))
    }

    @Test
    fun `drops the excluded fields, also if they are included`() {
        val exclude = """"exclude": {"id": "byType", "options": "time"}"""

        assertEquals(listOf(listOf("B", "C", "D")), frames.namesAfter("{$exclude}"))
        assertEquals(
            listOf(listOf("C")),
            frames.namesAfter("""{$exclude, "include": {"id": "byRegexp", "options": "/A|C/"}}"""),
        )
    }

    @Test
    fun `without a matcher, the data stays as it is`() {
        assertEquals(frames + frameOf(), (frames + frameOf()).after("filterFields"))
    }

    @Test
    fun `an unknown matcher is a problem`() {
        val options = """{"include": {"id": "byMagic"}}"""

        assertEquals("Unknown field matcher: byMagic", frames.problemOf("filterFields", options))
        assertEquals("Unknown frame matcher: byMagic", frames.problemOf("filterFrames", options))
    }

    private fun List<Frame>.namesAfter(options: String) =
        after("filterFields", options).map { frame -> frame.fields.map { it.name } }
}
