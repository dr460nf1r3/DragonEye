package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.CONNECTION
import org.dr460nf1r3.dragoneye.core.assistant.DISK_SILENCE
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.alert
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val SAVED = Outcome.Success(Unit)
private val LOST = Outcome.Failure(StackError.AnswerLost)
private val REFUSED = Outcome.Failure(StackError.AlreadyRequested)
private val SIGNED_OUT = Outcome.Failure(StackError.SignedOut)

/** The user opened the form of a suggestion and saves it. */
class SuggestionWritesTest {
    private val Chat.status: SuggestionStatus get() = suggestions().single().status

    @Test
    fun `the end of a write decides about its suggestion also after the user left the form`() =
        runTest {
            val ends: Map<Outcome<Unit>, SuggestionStatus> =
                mapOf(
                    SAVED to SuggestionStatus.Changed,
                    Outcome.Failure(StackError.Unreachable) to SuggestionStatus.Open(error = StackError.Unreachable),
                    LOST to SuggestionStatus.Failed(StackError.AnswerLost),
                )

            ends.forEach { (end, status) ->
                val bench = suggested()
                val answer = leaveFormAfterRequest(bench)
                assertEquals("$end", SuggestionStatus.Running, bench.suggestion.status)

                answer.complete(end)
                bench.run { }
                assertEquals("$end", status, bench.suggestion.status)

                bench.confirm()
                val writes = if (status is SuggestionStatus.Open) 1 else 0
                assertEquals("$end", writes, bench.silences.saved.size)
            }
        }

    @Test
    fun `the store has no open suggestion when the request goes out, also not after the end of the process`() =
        runTest {
            val bench = suggested()
            var atRequest: SuggestionStatus? = null

            leaveFormAfterRequest(bench) { atRequest = bench.kept().status }
            assertEquals(SuggestionStatus.Running, atRequest)

            val next = bench.engineIn(backgroundScope)
            next.open(bench.kept())
            val opened = next.state.value.chat
            assertEquals(SuggestionStatus.Failed(), opened?.status)
        }

    @Test
    fun `a write changes a chat that is only in the store, and one that opens during the write`() =
        runTest {
            val bench = suggested()
            val chat = bench.chat
            bench.run { startNew() }

            val answer = leaveFormAfterRequest(bench, chat)
            assertEquals(SuggestionStatus.Running, bench.kept().status)
            bench.engine.open(bench.kept())
            answer.complete(SAVED)
            bench.run { }

            assertEquals(SuggestionStatus.Changed, bench.suggestion.status)
            assertEquals(SuggestionStatus.Changed, bench.kept().status)
        }

    @Test
    fun `a chat that the phone does not keep has the state in memory`() =
        runTest {
            val bench = suggested(isKept = false)

            val answer = leaveFormAfterRequest(bench)
            assertEquals(SuggestionStatus.Running, bench.suggestion.status)
            answer.complete(SAVED)
            bench.run { }

            assertEquals(SuggestionStatus.Changed, bench.suggestion.status)
            assertEquals(emptyList<Chat>(), bench.chats.chats(PROFILE.id).first())
        }

    @Test
    fun `a confirmation while the form writes sends nothing`() =
        runTest {
            val bench = suggested()
            val answer = leaveFormAfterRequest(bench)

            bench.confirm()
            answer.complete(SAVED)
            bench.run { }

            assertEquals(emptyList<Any>(), bench.silences.saved)
            assertEquals(SuggestionStatus.Changed, bench.suggestion.status)
        }

    @Test
    fun `a form sends nothing during a confirmation, and nothing after it`() =
        runTest {
            val bench = suggested()
            val answered = CompletableDeferred<Unit>()
            var writes = 0
            val write = suspend { SAVED.also { writes++ } }
            bench.heldSilences.beforeAnswer = { answered.await() }
            bench.confirm()

            assertEquals(REFUSED, save(bench, write = write))
            answered.complete(Unit)
            bench.run { }
            assertTrue(bench.suggestion.status is SuggestionStatus.Done)
            assertEquals(REFUSED, save(bench, write = write))

            assertEquals(1 to 0, bench.silences.saved.size to writes)
        }

    @Test
    fun `a lost answer refuses the second save of the same form`() =
        runTest {
            val bench = suggested()

            assertEquals(LOST, save(bench) { LOST })
            assertEquals(REFUSED, save(bench) { SAVED })
        }

    @Test
    fun `a question to the user opens the suggestion again, and the next save counts`() =
        runTest {
            val bench = suggested(alerts = 11)
            bench.confirm()
            assertEquals(SuggestionStatus.NeedsConfirmation(alerts = 11), bench.suggestion.status)

            assertEquals(SAVED, save(bench, isSaved = false) { SAVED })
            assertEquals(SuggestionStatus.Open(), bench.suggestion.status)

            assertEquals(SAVED, save(bench) { SAVED })
            assertEquals(SuggestionStatus.Changed, bench.suggestion.status)
        }

    /** The console stays open after a save, so the user can save the query with another name. */
    @Test
    fun `an open form can save again`() =
        runTest {
            val bench = suggested()
            save(bench) { SAVED }

            assertEquals(LOST, save(bench) { LOST })
            assertEquals(SuggestionStatus.Changed, bench.suggestion.status)
        }

    @Test
    fun `another profile stops the write, and its result is unknown`() =
        runTest {
            val bench = suggested()
            val result = backgroundScope.async { save(bench) { awaitCancellation() } }
            bench.run { }

            bench.activateWork()

            assertEquals(SIGNED_OUT, result.await())
            assertEquals(SuggestionStatus.Failed(), bench.suggestion.status)
        }

    @Test
    fun `the form of a former owner sends nothing`() =
        runTest {
            val bench = suggested()
            var writes = 0
            bench.activateWork()

            assertEquals(SIGNED_OUT, save(bench) { SAVED.also { writes++ } })
            assertEquals(0, writes)
        }

    private fun TestScope.suggested(
        alerts: Int = 1,
        isKept: Boolean = true,
    ): AssistantBench {
        val bench = AssistantBench(this)
        val choice = AssistantChoice(CONNECTION.id, Access.SUGGEST_CHANGES, areChatsKept = isKept)
        bench.settings.choices.value = mapOf(PROFILE.id to choice)
        bench.alerts.alerts += List(alerts) { alert("DiskFull", instance = "node-$it") }
        bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)
        return bench
    }

    private suspend fun save(
        bench: AssistantBench,
        isSaved: Boolean = true,
        write: suspend () -> Outcome<Unit>,
    ): Outcome<Unit> =
        bench.forms.write(chat = bench.chat.id, id = SuggestionId(1), isSaved = { isSaved }, write = write)

    private fun TestScope.leaveFormAfterRequest(
        bench: AssistantBench,
        chat: Chat = bench.chat,
        onRequest: suspend () -> Unit = {},
    ): CompletableDeferred<Outcome<Unit>> {
        val answer = CompletableDeferred<Outcome<Unit>>()
        val form = CoroutineScope(backgroundScope.coroutineContext + Job())
        form.launch {
            bench.forms.write(chat = chat.id, id = SuggestionId(1), isSaved = { true }) {
                onRequest()
                answer.await()
            }
        }
        bench.run { }
        form.cancel()
        bench.run { }
        return answer
    }

    private suspend fun AssistantBench.kept(): Chat = chats.chats(PROFILE.id).first().single()

    private suspend fun AssistantBench.activateWork() {
        val work = PROFILE.copy(id = ProfileId("work"))
        profiles.save(work)
        profiles.activate(work.id)
        run { }
    }
}
