package org.dr460nf1r3.dragoneye.core.assistant.tool

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A model can write anything, and nothing of it can end the app. */
class OddInputTest {
    @Test
    fun `an extreme time is an error of the input`() =
        runTest {
            val bench = AssistantBench(this)
            listOf(
                """{"from": "+999999999-12-31T00:00:00Z||+1y", "to": "now"}""",
                """{"from": "now-1h", "to": "+999999999-12-31T00:00:00Z"}""",
                """{"from": "-999999999-01-01T00:00:00Z", "to": "now"}""",
            ).forEach { input ->
                val result = bench.read(ToolName.LIST_ANNOTATIONS, input)
                assertTrue(result.content, "is no period" in result.content)
            }
        }

    @Test
    fun `a matcher that is too long is an error of the input`() =
        runTest {
            val matcher = """job=\"${"a".repeat(19_000)}\""""
            val result = AssistantBench(this).read(ToolName.LIST_ALERTS, """{"matchers": ["$matcher"]}""")

            assertTrue(result.content, "too large" in result.content)
        }

    @Test
    fun `an expression with many brackets goes to the server`() =
        runTest {
            val bench = AssistantBench(this)
            listOf("(", "sum(", "{", "[", "-", "a|").forEach { part ->
                val expression = part.repeat(19_000 / part.length)
                bench.read(ToolName.QUERY_LOGS, """{"expression": "$expression"}""")

                assertEquals(
                    expression,
                    bench.logs.queries
                        .last()
                        .expression,
                )
            }
        }
}
