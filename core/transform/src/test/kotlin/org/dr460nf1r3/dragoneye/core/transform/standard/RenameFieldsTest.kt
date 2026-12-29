package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Runs `rename` with one frame and with several.
 * Ported from packages/grafana-data/src/transformations/transformers/rename.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class RenameFieldsTest {
    private val weather =
        listOf(frameOf(times("time", 3000), numbers("temperature", 10.3), numbers("humidity", 80)))

    @Test
    fun `gives the fields other names`() {
        val names = """{"time": "Total time", "humidity": "Moistness", "temperature": "how cold is it?"}"""

        assertEquals(listOf("Total time", "how cold is it?", "Moistness"), weather.shownAfter(names))
    }

    @Test
    fun `a field without another name keeps its name`() {
        val names = """{"time": "ttl", "pressure": "p", "humidity": "hum", "temperature": ""}"""

        assertEquals(listOf("ttl", null, "hum"), weather.shownAfter(names))
        assertEquals(listOf(null, null, null), weather.shownAfter("{}"))
    }

    @Test
    fun `the name of a field does not contain the name of its frame`() {
        val frames = listOf("a", "b").map { frameOf(numbers("load", 1), name = it) }

        assertEquals(listOf("cpu", "cpu"), frames.shownAfter("""{"load": "cpu", "a load": "wrong"}"""))
    }

    private fun List<Frame>.shownAfter(names: String) =
        after("rename", options = """{"renameByName": $names}""").flatMap { it.fields }.map { it.options.displayName }
}
