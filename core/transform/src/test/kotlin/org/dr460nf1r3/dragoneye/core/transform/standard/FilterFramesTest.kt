package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Three queries go through both filters for frames.
 * Ported from packages/grafana-data/src/transformations/transformers/filterByRefId.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class FilterFramesTest {
    private val frames = listOf("A", "B", "C").map { frameOf(refId = it, name = "frame $it") }

    @Test
    fun `keeps the results of the included queries`() {
        val cases =
            mapOf(
                "{}" to "ABC",
                """{"include": ""}""" to "ABC",
                """{"include": "A|B"}""" to "AB",
                """{"include": "/A|B/"}""" to "AB",
                """{"exclude": "A|B"}""" to "C",
                """{"include": "A|B", "exclude": "B"}""" to "A",
            )

        cases.forEach { (options, expected) ->
            assertEquals(options, expected, frames.after("filterByRefId", options).ids())
        }
    }

    @Test
    fun `the matcher of a frame can use its name`() {
        val exclude = """"exclude": {"id": "byName", "options": "/B$/"}"""
        val options = """{$exclude, "include": {"id": "byRefId", "options": "B|C"}}"""

        assertEquals("C", frames.after("filterFrames", options).ids())
        assertEquals("ABC", frames.after("filterFrames").ids())
    }

    private fun List<Frame>.ids() = joinToString("") { it.refId }
}
