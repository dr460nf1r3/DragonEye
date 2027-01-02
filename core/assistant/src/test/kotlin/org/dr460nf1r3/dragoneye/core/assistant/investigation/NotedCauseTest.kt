package org.dr460nf1r3.dragoneye.core.assistant.investigation

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.call
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.finished
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

private val NOTE =
    call(
        tool = ToolName.SUGGEST_ANNOTATION,
        input = """{"kind": "CREATE", "text": "The backup filled the disk.", "tags": ["root-cause"]}""",
        id = "note",
    )

/** An investigation suggests an annotation with the cause together with its verdict. */
class NotedCauseTest {
    @Test
    fun `the annotation is open in the chat, and nothing is written`() =
        runTest {
            val bench = investigated(this, NOTE, verdict())

            val turn = bench.turn()
            assertEquals(listOf(SuggestionStatus.Open()), turn.suggestions.map { it.status })
            assertEquals(emptyMap<Long, Any>(), bench.assistant.editor.annotations)
        }

    /** The user opens the notification later than the suggestion is valid. */
    @Test
    fun `the user can check and confirm the annotation later`() =
        runTest {
            val bench = investigated(this, NOTE, verdict())
            val engine = bench.assistant.engineIn(backgroundScope)
            val chat = bench.chats().single()
            val id =
                bench
                    .turn()
                    .suggestions
                    .single()
                    .id
            bench.assistant.clock.pass(Duration.ofMinutes(20))
            engine.open(chat)

            engine.suggestions.confirm(chat.id, id)
            testScheduler.runCurrent()
            assertEquals(emptyList<Any>(), bench.assistant.editor.targets)
            assertEquals(
                SuggestionStatus.Open(isRenewed = true),
                bench
                    .turn()
                    .suggestions
                    .single()
                    .status,
            )

            engine.suggestions.confirm(chat.id, id)
            testScheduler.runCurrent()
            assertEquals(listOf<Any>(AnnotationTarget.Organisation), bench.assistant.editor.targets)
        }

    @Test
    fun `no annotation goes with the verdict that the cause is not clear, or comes before a verdict`() =
        runTest {
            val unclear = verdict("NOT_CLEAR", reason = "The logs are missing.")
            listOf(listOf(NOTE, unclear), listOf(NOTE)).forEach { calls ->
                val turn = investigated(this, *calls.toTypedArray()).turn()

                assertEquals("$calls", emptyList<Any>(), turn.suggestions)
                assertTrue("$calls", turn.steps.single().state is StepState.Failed)
            }
        }

    @Test
    fun `the order names the annotation only if the model has its tool`() =
        runTest {
            val orders =
                listOf(Access.READ_ONLY, Access.SUGGEST_CHANGES).map { access ->
                    val bench = InvestigationBench(this, active = PROFILE).apply { queue() }
                    bench.allow(access)
                    bench.judges()
                    bench.run()
                    val request = bench.model.requests[0]
                    assertEquals(access.hasSuggestions, "suggest_annotation" in request.toolNames)
                    (request.messages.single() as ModelMessage.User).text
                }

            assertFalse(orders[0], "suggest the annotation" in orders[0])
            assertTrue(orders[1], "suggest the annotation" in orders[1])
            assertTrue("Earlier annotations" in orders[0] && "Earlier annotations" in orders[1])
        }

    private suspend fun investigated(
        test: TestScope,
        vararg calls: ToolCall,
    ): InvestigationBench {
        val bench = InvestigationBench(test, active = PROFILE).apply { queue() }
        bench.model.answers(finished("", *calls))
        bench.model.answers(finished("Delete old files."))
        bench.run()
        return bench
    }

    private suspend fun InvestigationBench.turn() =
        chats()
            .single()
            .turns
            .single()
}
