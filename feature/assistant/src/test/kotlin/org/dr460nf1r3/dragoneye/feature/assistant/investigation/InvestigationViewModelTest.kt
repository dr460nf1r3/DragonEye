package org.dr460nf1r3.dragoneye.feature.assistant.investigation

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatConnection
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.notify.Investigation
import org.dr460nf1r3.dragoneye.core.notify.InvestigationProblem
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.feature.assistant.CLOUD
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatBench
import org.dr460nf1r3.dragoneye.feature.assistant.chat.NOW
import org.dr460nf1r3.dragoneye.feature.assistant.chat.WORK
import org.dr460nf1r3.dragoneye.feature.assistant.chat.finished
import org.dr460nf1r3.dragoneye.testing.fakes.FakeInvestigationStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.dr460nf1r3.dragoneye.testing.fakes.sampleChat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val GROUP = "group"
private const val QUESTION = "Which backups can I delete?"

@RunWith(RobolectricTestRunner::class)
class InvestigationViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val home = SAMPLE_PROFILE.id
    private val bench = ChatBench()
    private val store = FakeInvestigationStore()
    private val cloud =
        ChatConnection(id = CLOUD.id, format = CLOUD.format, address = CLOUD.address, model = CLOUD.model)
    private val kept =
        sampleChat(CHAT).run { copy(turns = listOf(FIRST_ANSWER), setup = setup.copy(connection = cloud)) }
    private val InvestigationViewModel.shown get() = page.value as InvestigationPage.Shown
    private val InvestigationViewModel.questions get() = shown.chat.turns.map { it.turn.question }

    @Test
    fun `the page follows the run, and the answer opens with the verdict`() =
        runTest {
            save(investigation(InvestigationState.Running(NOW)))
            val viewModel = page()
            assertEquals(InvestigationState.Running(NOW), viewModel.shown.investigation.state)

            bench.chats.save(kept.copy(turns = listOf(FIRST_ANSWER.copy(end = null))))
            assertNull("The run still writes this chat", viewModel.shown.chat.chat)

            bench.chats.save(kept)
            save(investigation())

            assertEquals(judged(), viewModel.shown.investigation.state)
            assertEquals(kept.id, viewModel.shown.chat.chat)
            assertEquals(1, viewModel.shown.unasked)
            assertFalse(viewModel.shown.hasFollowUp)
        }

    @Test
    fun `a follow-up question goes on in the chat of the investigation`() =
        runTest {
            bench.chats.save(kept)
            save(investigation())
            val viewModel = page()
            assertEquals(ScreenContext.Nothing, viewModel.shown.chat.context)

            viewModel.ask(QUESTION)

            assertEquals(kept.id, viewModel.shown.chat.chat)
            assertEquals(listOf(FIRST_ANSWER.question, QUESTION), viewModel.questions)
            assertTrue(viewModel.shown.hasFollowUp)
        }

    @Test
    fun `without the chat a question starts a new one with the alert and the verdict`() =
        runTest {
            save(investigation())
            val viewModel = page()
            assertFalse(viewModel.shown.hasFollowUp)

            viewModel.ask(QUESTION)

            assertTrue(bench.sent, "DiskFull" in bench.sent)
            assertTrue(bench.sent, STEP_IN_REASON in bench.sent)
            assertEquals(0, viewModel.shown.unasked)
            assertTrue(viewModel.shown.hasFollowUp)
            assertEquals("The model knows the alert", ScreenContext.Nothing, viewModel.shown.chat.context)
        }

    @Test
    fun `a question during the run is not replaced by the answer`() =
        runTest {
            save(investigation(InvestigationState.Running(NOW)))
            val viewModel = page()
            viewModel.ask(QUESTION)

            bench.chats.save(kept)
            save(investigation())

            assertEquals(judged(), viewModel.shown.investigation.state)
            assertEquals(listOf(QUESTION), viewModel.questions)
        }

    @Test
    fun `the answer of a second investigation replaces the first one`() =
        runTest {
            bench.chats.save(kept)
            save(investigation())
            val viewModel = page()

            bench.chats.save(sampleChat("second").copy(turns = listOf(FIRST_ANSWER.copy(question = "Second"))))
            save(investigation().copy(chat = "second"))

            assertEquals(listOf("Second"), viewModel.questions)
            assertEquals(1, viewModel.shown.unasked)
        }

    @Test
    fun `the page says that an alert is over, but not while the user reads its verdict`() =
        runTest {
            val viewModel = page()
            assertEquals(InvestigationPage.Over, viewModel.page.value)

            save(investigation(InvestigationState.Running(NOW)))
            save(null)
            assertEquals(InvestigationPage.Over, viewModel.page.value)

            val failed = investigation(InvestigationState.Failed(InvestigationProblem.UNREACHABLE))
            save(failed)
            save(null)
            assertEquals(failed, viewModel.shown.investigation)
            assertEquals(InvestigationPage.Over, page().page.value)
        }

    @Test
    fun `the follow-up chat opens again after the end of the process`() =
        runTest {
            bench.chats.save(kept)
            save(investigation())
            val saved = SavedStateHandle()
            val before = page(saved)
            before.session.startNew()
            before.ask(QUESTION)

            val after = page(SavedStateHandle(saved.keys().associateWith { saved.get<Any>(it) }))

            assertEquals(listOf(QUESTION), after.questions)
        }

    @Test
    fun `nothing stays for the next owner`() =
        runTest {
            bench.chats.save(kept)
            save(investigation())
            val viewModel = page()

            bench.profiles.activate(WORK.id)

            assertEquals(InvestigationPage.Loading, viewModel.page.value)
            assertNull(viewModel.session.state.value.chat)
        }

    private suspend fun save(investigation: Investigation?) {
        val key = NotificationKey(GROUP)
        store.updateState(home) { all ->
            all.copy(groups = if (investigation == null) emptyMap() else mapOf(key to investigation))
        }
    }

    private fun InvestigationViewModel.ask(question: String) {
        bench.model.willAnswer(finished("The old ones."))
        session.questions.ask(question)
    }

    private fun TestScope.page(saved: SavedStateHandle = SavedStateHandle()): InvestigationViewModel {
        bench.settings.choose(home, AssistantChoice(CLOUD.id, Access.SUGGEST_CHANGES))
        val viewModel =
            InvestigationViewModel(
                group = GROUP,
                own = bench.profiles.own(),
                store = store,
                parts = bench.parts(),
                saved = saved,
            )
        viewModel.page.launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
        return viewModel
    }
}
