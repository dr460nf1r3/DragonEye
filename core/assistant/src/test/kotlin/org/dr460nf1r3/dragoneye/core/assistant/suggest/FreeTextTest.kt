package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.annotate
import org.dr460nf1r3.dragoneye.core.assistant.dashboard
import org.dr460nf1r3.dragoneye.core.assistant.failureOf
import org.dr460nf1r3.dragoneye.core.assistant.panel
import org.dr460nf1r3.dragoneye.core.assistant.silence
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val LONG = "is longer than 1000 characters"
private const val HIDDEN = "has a control character or a hidden character"

/** The user confirms what the card shows, so the model cannot write what the user would not see. */
class FreeTextTest {
    @Test
    fun `a text of the model that is too long or has hidden signs is no suggestion`() =
        runTest {
            val bench = AssistantBench(this)
            bench.catalog.dashboards += dashboard(panel("cpu"))
            bench.silences.silences += silence()
            val fields =
                listOf(
                    Field(ToolName.SUGGEST_SILENCE) {
                        """{"kind": "CREATE", "matchers": ["a=\"b\""], "minutes": 5, "comment": "$it"}"""
                    },
                    Field(ToolName.SUGGEST_SILENCE) { """{"kind": "CHANGE", "id": "s1", "comment": "$it"}""" },
                    Field(ToolName.SUGGEST_SILENCE) {
                        """{"kind": "CREATE", "matchers": ["a=\"$it\""], "minutes": 5, "comment": "c"}"""
                    },
                    Field(ToolName.SUGGEST_NOTIFICATION_RULE) { """{"matchers": ["a=\"$it\""]}""" },
                    Field(ToolName.SUGGEST_ACKNOWLEDGEMENT) { """{"fingerprints": ["x"], "reason": "$it"}""" },
                    Field(ToolName.SUGGEST_ANNOTATION) {
                        """{"kind": "CREATE", "dashboard": "nodes", "panel": "cpu", "text": "$it"}"""
                    },
                    Field(ToolName.SUGGEST_ANNOTATION) {
                        """{"kind": "CREATE", "dashboard": "nodes", "panel": "cpu", "text": "a", "tags": ["$it"]}"""
                    },
                    Field(ToolName.SUGGEST_SAVED_QUERY) {
                        """{"name": "$it", "expression": "up", "language": "PROMQL"}"""
                    },
                    Field(ToolName.SUGGEST_SAVED_QUERY) {
                        """{"name": "a", "expression": "up # $it", "language": "PROMQL"}"""
                    },
                )

            fields.forEach { (tool, input) ->
                val long = bench.failureOf(tool, input("x".repeat(1_001)))
                assertTrue("$tool: $long", LONG in long)
                listOf("""ok \u001B]anything\u0007""", """safe\u202Egpj""", """a\u200Bb""").forEach { text ->
                    val hidden = bench.failureOf(tool, input(text))
                    assertTrue("$tool $text: $hidden", HIDDEN in hidden)
                }
            }
        }

    /** The form for an annotation has several lines, and the one for a silence has one. */
    @Test
    fun `only the text of an annotation can have several lines`() =
        runTest {
            val bench = AssistantBench(this)
            val annotation =
                bench.annotate(
                    """{"kind": "CREATE", "dashboard": "nodes", "panel": "cpu", "text": "one\ntwo", "tags": ["a"]}""",
                )
            assertEquals("one\ntwo", (annotation.action as SuggestedAction.CreateAnnotation).values.text)

            val input = """{"kind": "CREATE", "matchers": ["a=\"b\""], "minutes": 5, "comment": "one\ntwo"}"""
            val failure = bench.failureOf(ToolName.SUGGEST_SILENCE, input)
            assertTrue(failure, HIDDEN in failure)
        }

    /** Each tag has a permitted length, but the card shows them together. */
    @Test
    fun `the tags together have a limit too`() =
        runTest {
            val bench = AssistantBench(this)
            bench.catalog.dashboards += dashboard(panel("cpu"))
            val tags = List(20) { "\"" + "x".repeat(60) + it + "\"" }

            val failure =
                bench.failureOf(
                    ToolName.SUGGEST_ANNOTATION,
                    """{"kind": "CREATE", "dashboard": "nodes", "panel": "cpu", "text": "a", "tags": $tags}""",
                )

            assertTrue(failure, LONG in failure)
        }

    /** The card shows the hidden signs, so the suggestion must have them. */
    @Test
    fun `the names of the stack stay as they are`() =
        runTest {
            val bench = AssistantBench(this)
            val title = "Nodes\u001B[8m of eu"
            bench.catalog.dashboards += dashboard().copy(title = title)

            val action = bench.suggest(ToolName.SUGGEST_STAR, """{"dashboard": "nodes", "isStarred": true}""").action

            assertEquals(title, (action as SuggestedAction.Star).dashboard)
        }

    private data class Field(
        val tool: ToolName,
        val input: (String) -> String,
    )
}
