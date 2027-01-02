package org.dr460nf1r3.dragoneye.core.assistant.tool

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolboxTest {
    @Test
    fun `each access has the tools of the one before in the same order`() =
        runTest {
            val toolbox = AssistantBench(this).toolbox
            val all = ToolName.entries - ToolName.GIVE_VERDICT

            assertEquals(all, toolbox.namesFor(PROFILE, Access.FREE_QUERIES))
            val free = listOf(ToolName.LIST_DATA_SOURCES, ToolName.QUERY_DATA_SOURCE)
            assertEquals(all - free, toolbox.namesFor(PROFILE, Access.SUGGEST_CHANGES))
            val reading = toolbox.namesFor(PROFILE, Access.READ_ONLY)
            assertEquals((all - free).filterNot { it.text.startsWith("suggest_") }, reading)

            val mixed = listOf(ToolName.LIST_SILENCES, ToolName.LIST_ALERTS)
            assertEquals(listOf("list_alerts", "list_silences"), toolbox.descriptions(mixed).map { it.name })
        }

    @Test
    fun `a tool without its service is not in the list`() =
        runTest {
            val missing =
                ToolName.entries - AssistantBench(this).toolbox.namesFor(SAMPLE_PROFILE, Access.FREE_QUERIES)

            assertEquals(
                listOf(
                    ToolName.LIST_ALERTS,
                    ToolName.ALERT_HISTORY,
                    ToolName.LIST_SILENCES,
                    ToolName.QUERY_LOGS,
                    ToolName.FIND_LOG_LABELS,
                    ToolName.SUGGEST_ACKNOWLEDGEMENT,
                    ToolName.SUGGEST_SILENCE,
                    ToolName.GIVE_VERDICT,
                ),
                missing,
            )
        }

    @Test
    fun `a long result is cut at a line and says how much is missing`() {
        val line = "x".repeat(99)
        val text = List(1_000) { line }.joinToString("\n")

        val result = asData("test", text)

        assertTrue("${result.length}", result.length in 15_000..AssistantLimits.RESULT_CHARACTERS)
        val shown = result.lines().count { it == line }
        val missing = text.length - (shown * 100 - 1)
        assertTrue(result, result.contains("[The result is cut here. $missing more characters are missing."))
        assertTrue(result.endsWith("\n</data>"))
    }

    /** A sign that nobody sees can turn a line around on the screen. */
    @Test
    fun `a text of the stack is one line without hidden signs`() {
        assertEquals("one\\ntwo", shortLine("one\r\ntwo"))
        assertTrue('\u202E' !in shortLine("a\u202Eb"))
        assertTrue(shortLine("y".repeat(9_000)).endsWith("… [8000 more characters]"))
    }
}
