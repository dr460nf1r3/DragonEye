package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.DISK_SILENCE
import org.dr460nf1r3.dragoneye.core.assistant.NOW
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.alert
import org.dr460nf1r3.dragoneye.core.assistant.call
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.silence
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

class SuggestionTest {
    @Test
    fun `a suggestion writes nothing until the user confirms it, and Undo takes it back`() =
        runTest {
            val bench = benchWith(alerts = 1)

            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)
            assertEquals(emptyList<Any>(), bench.silences.saved)
            assertEquals(SuggestionStatus.Open() to 1, bench.suggestion.status to bench.suggestion.alerts)
            assertEquals(
                StepState.Suggested(SuggestionId(1)),
                bench.turn.steps
                    .single()
                    .state,
            )
            val result = (bench.chat.messages[2] as ModelMessage.Results).results.single()
            assertTrue(result.content, "It is NOT carried out" in result.content)

            bench.confirm()
            assertTrue(bench.suggestion.status is SuggestionStatus.Done)
            val saved = bench.silences.saved.single()
            assertEquals("dragon" to NOW + Duration.ofMinutes(60), saved.creator to saved.end)
            assertEquals("Waiting for a disk (suggested by the assistant of DragonEye)", saved.comment)

            bench.confirm()
            assertEquals(1, bench.silences.saved.size)

            bench.undo()
            assertEquals(SuggestionStatus.Undone, bench.suggestion.status)
            assertEquals(listOf(SilenceState.EXPIRED), bench.silences.silences.map { it.state })
        }

    @Test
    fun `the model hears of each result with the next question and never before`() =
        runTest {
            val bench = benchWith(alerts = 1)
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)
            val requests = bench.model.requests.size

            bench.confirm()
            assertEquals(requests, bench.model.requests.size)

            bench.ask("Thanks")
            assertTrue(bench.lastQuestion(), "Suggestion 1 (silence for 60 minutes" in bench.lastQuestion())
            assertTrue("the app carried it out" in bench.lastQuestion())

            bench.ask("And now?")
            assertFalse("Suggestion 1" in bench.lastQuestion())

            bench.undo(SuggestionId(1))
            bench.ask("Again?")
            assertTrue("then took it back" in bench.lastQuestion())
        }

    @Test
    fun `a text of the user confirms nothing`() =
        runTest {
            val bench = benchWith(alerts = 1)
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)

            bench.ask("Yes, do it")

            assertEquals(emptyList<Any>(), bench.silences.saved)
            assertTrue("still open, and nothing is changed" in bench.lastQuestion())
        }

    @Test
    fun `many alerts need a second confirmation and the unlock of the app lock`() =
        runTest {
            val bench = benchWith(alerts = 11)
            bench.appLock.enabled.value = true
            bench.unlock.result = UnlockResult.Dismissed
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)

            bench.confirmMany()
            assertEquals("The first tap must come first", SuggestionStatus.Open(), bench.suggestion.status)

            bench.confirm()
            assertEquals(SuggestionStatus.NeedsConfirmation(alerts = 11), bench.suggestion.status)
            bench.confirm()
            assertEquals("A double tap is no confirmation", 0, bench.unlock.requests)

            bench.confirmMany()
            assertEquals(SuggestionStatus.NeedsConfirmation(11, UnlockResult.Dismissed), bench.suggestion.status)
            assertEquals(emptyList<Any>(), bench.silences.saved)

            bench.run { suggestions.cancelConfirmation(bench.chatId, bench.suggestion.id) }
            assertEquals(SuggestionStatus.Open(), bench.suggestion.status)

            bench.unlock.result = UnlockResult.Unlocked
            bench.confirm()
            bench.confirmMany()
            assertTrue(bench.suggestion.status is SuggestionStatus.Done)
            assertEquals(1, bench.silences.saved.size)
        }

    @Test
    fun `an old suggestion only counts the alerts again, and the user confirms the new number`() =
        runTest {
            val bench = benchWith(alerts = 1)
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)
            bench.clock.pass(Duration.ofMinutes(15))
            bench.alerts.alerts += alert("DiskFull", instance = "new")

            bench.confirm()
            assertEquals(emptyList<Any>(), bench.silences.saved)
            assertEquals(
                SuggestionStatus.Open(isRenewed = true) to 2,
                bench.suggestion.status to bench.suggestion.alerts,
            )

            bench.confirm()
            assertTrue(bench.suggestion.status is SuggestionStatus.Done)
        }

    @Test
    fun `an old chat cannot change anything after the access became read only`() =
        runTest {
            val bench = benchWith(alerts = 1)
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)
            bench.settings.update(PROFILE.id) { it.copy(access = Access.READ_ONLY) }

            bench.confirm()
            assertEquals(refused(SuggestionStatus.Reason.READ_ONLY), bench.suggestion.status)
            assertEquals(emptyList<Any>(), bench.silences.saved)

            bench.model.calls(call(ToolName.SUGGEST_SILENCE, DISK_SILENCE))
            bench.ask("Suggest it again")
            assertEquals(
                StepState.Failed("The user lowered the access, so you cannot use this tool now."),
                bench.turn.steps
                    .single()
                    .state,
            )
            assertEquals(emptyList<Any>(), bench.turn.suggestions)
        }

    @Test
    fun `a suggestion of one profile writes nothing in another one`() =
        runTest {
            val bench = benchWith(alerts = 1)
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)
            val work = PROFILE.copy(id = ProfileId("work"))
            bench.profiles.save(work)
            bench.profiles.activate(work.id)

            bench.confirm()

            assertEquals(refused(SuggestionStatus.Reason.OTHER_PROFILE), bench.suggestion.status)
            assertEquals(emptyList<Any>(), bench.silences.saved)
        }

    /** The card shows the old values, so the tap would not mean the new ones. */
    @Test
    fun `a silence that another person changed is not changed again`() =
        runTest {
            val bench = benchWith(alerts = 1)
            bench.silences.silences += silence()
            bench.suggest(ToolName.SUGGEST_SILENCE, """{"kind": "EXTEND", "id": "s1", "minutes": 60}""")
            bench.silences.silences.replaceAll { it.copy(comment = "Another reason") }

            bench.confirm()

            assertEquals(refused(SuggestionStatus.Reason.OUTDATED), bench.suggestion.status)
            assertEquals(emptyList<Any>(), bench.silences.saved)
        }

    @Test
    fun `the user can repeat a write that failed, but not one with an unknown result`() =
        runTest {
            val bench = benchWith(alerts = 1)
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)
            bench.silences.error = StackError.Unreachable

            bench.confirm()
            assertEquals(SuggestionStatus.Open(error = StackError.Unreachable), bench.suggestion.status)

            bench.silences.error = null
            bench.silences.areAnswersLost = true
            bench.confirm()
            assertEquals(SuggestionStatus.Failed(StackError.AnswerLost), bench.suggestion.status)

            bench.confirm()
            assertEquals(1, bench.silences.saved.size)
        }

    @Test
    fun `a failed undo can run again`() =
        runTest {
            val bench = benchWith(alerts = 1)
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)
            bench.confirm()
            bench.silences.error = StackError.Unreachable

            bench.undo()
            val status = bench.suggestion.status as SuggestionStatus.Done
            assertEquals(StackError.Unreachable, status.undoError)

            bench.silences.error = null
            bench.undo()
            assertEquals(SuggestionStatus.Undone, bench.suggestion.status)
        }

    @Test
    fun `a suggestion that is dismissed is over`() =
        runTest {
            val bench = benchWith(alerts = 1)
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)
            bench.run { suggestions.dismiss(bench.chatId, bench.suggestion.id) }
            bench.confirm()
            assertEquals(SuggestionStatus.Dismissed, bench.suggestion.status)
            assertEquals(emptyList<Any>(), bench.silences.saved)
        }

    /** The user leaves the screen right after the tap. */
    @Test
    fun `a confirmed write goes on after the end of the screen`() =
        runTest {
            val bench = benchWith(alerts = 1)
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)
            val screen = CoroutineScope(backgroundScope.coroutineContext + Job())
            val engine = bench.engineIn(screen)
            engine.open(bench.chat)

            engine.suggestions.confirm(bench.chatId, bench.suggestion.id)
            screen.cancel()
            bench.run { }

            assertEquals(1, bench.silences.saved.size)
        }

    /** The write ends while the screen has a new chat, so the result must go into the kept one. */
    @Test
    fun `the result of a write reaches its chat also behind another chat`() =
        runTest {
            val bench = benchWith(alerts = 1)
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)

            bench.run {
                suggestions.confirm(bench.chatId, SuggestionId(1))
                startNew()
            }

            assertNull(bench.engine.state.value.chat)
            val kept =
                bench.chats
                    .chats(PROFILE.id)
                    .first()
                    .single()
            assertTrue(kept.suggestions().single().status is SuggestionStatus.Done)
        }

    /** Another save runs when the result comes, and the user leaves the chat before it ends. */
    @Test
    fun `the result of a write is kept also if the user leaves while the store is slow`() =
        runTest {
            val bench = benchWith(alerts = 1)
            val answered = CompletableDeferred<Unit>()
            val written = CompletableDeferred<Unit>()
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)
            bench.heldSilences.beforeAnswer = { answered.await() }
            bench.confirm()

            bench.chats.whileSaving = { written.await() }
            bench.ask("Is it silent?")
            bench.run { answered.complete(Unit) }
            bench.run { startNew() }
            bench.run { written.complete(Unit) }

            val kept =
                bench.chats
                    .chats(PROFILE.id)
                    .first()
                    .single()
            assertTrue("${kept.suggestions()}", kept.suggestions().single().status is SuggestionStatus.Done)
        }

    /** The server can have the silence, so the card must not say that nothing changed. */
    @Test
    fun `the result of a write is unknown if another profile follows during it`() =
        runTest {
            val bench = benchWith(alerts = 1)
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)
            bench.heldSilences.beforeAnswer = { awaitCancellation() }
            bench.confirm()
            assertEquals(1, bench.silences.saved.size)

            val work = PROFILE.copy(id = ProfileId("work"))
            bench.profiles.save(work)
            bench.profiles.activate(work.id)
            bench.run { }

            assertEquals(SuggestionStatus.Failed(), bench.suggestion.status)
        }

    private fun TestScope.benchWith(alerts: Int) =
        AssistantBench(this).also { bench ->
            bench.alerts.alerts += List(alerts) { alert("DiskFull", instance = "$it") }
        }

    private fun AssistantBench.lastQuestion() =
        (
            model.requests
                .last()
                .messages
                .last { it is ModelMessage.User } as ModelMessage.User
        ).text

    private fun refused(reason: SuggestionStatus.Reason) = SuggestionStatus.Refused(reason)
}
