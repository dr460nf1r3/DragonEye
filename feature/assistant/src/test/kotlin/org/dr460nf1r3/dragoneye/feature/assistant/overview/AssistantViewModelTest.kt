package org.dr460nf1r3.dragoneye.feature.assistant.overview

import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.InvestigationChoice
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.feature.assistant.CLOUD
import org.dr460nf1r3.dragoneye.feature.assistant.LOCAL
import org.dr460nf1r3.dragoneye.feature.assistant.name
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAssistantSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AssistantViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val home = SAMPLE_PROFILE.id
    private val work = ProfileId("work")
    private val settings = FakeAssistantSettings(CLOUD, LOCAL)
    private val display = FakeNotificationDisplay()
    private val notifications = FakeNotificationStore()
    private val deleted = mutableListOf<ProfileId>()
    private var deletion: Outcome<Unit> = Outcome.Success(Unit)
    private val AssistantViewModel.notice get() = (state.value as AssistantState.On).notice
    private val AssistantViewModel.areNotificationsOn get() = (state.value as AssistantState.On).areNotificationsOn

    @Test
    fun `the assistant is off until the profile has a connection that exists`() =
        runTest {
            val viewModel = page()
            assertEquals(AssistantState.Off, viewModel.state.value)

            settings.choose(home, AssistantChoice(CLOUD.id, Access.SUGGEST_CHANGES, prompt = "Own"))

            val on =
                AssistantState.On(
                    profile = "Home",
                    model = CLOUD.name(),
                    access = Access.SUGGEST_CHANGES,
                    isPromptEdited = true,
                )
            assertEquals(on, viewModel.state.value)

            settings.delete(CLOUD.id)

            assertEquals(AssistantState.Off, viewModel.state.value)
        }

    @Test
    fun `a choice goes to this profile only`() =
        runTest {
            val viewModel = page()
            listOf(home, work).forEach(::useIn)

            viewModel.choose(Access.SUGGEST_CHANGES)
            viewModel.keepChats(false)
            viewModel.turnOff()

            val off = AssistantChoice(connection = null, access = Access.SUGGEST_CHANGES, areChatsKept = false)
            assertEquals(off, settings.choiceOf(home))
            assertEquals(AssistantChoice(CLOUD.id), settings.choiceOf(work))
            assertEquals(listOf(CLOUD, LOCAL), settings.connections.value)
        }

    @Test
    fun `the choice of the investigations goes to this profile only`() =
        runTest {
            val viewModel = page()
            listOf(home, work).forEach(::useIn)
            val choice = InvestigationChoice(isOn = true, from = AlertSeverity.OTHER, mostInOneHour = 10)

            viewModel.investigate(choice)

            assertEquals(choice, (viewModel.state.value as AssistantState.On).investigation)
            assertEquals(choice, settings.choiceOf(home).investigation)
            assertEquals(InvestigationChoice(), settings.choiceOf(work).investigation)
        }

    @Test
    fun `the page knows if Android or the profile blocks the notifications`() =
        runTest {
            val viewModel = page()
            useIn(home)
            assertTrue(viewModel.areNotificationsOn)

            display.isPermitted = false
            viewModel.refresh()
            assertFalse(viewModel.areNotificationsOn)

            display.isPermitted = true
            viewModel.refresh()
            notifications.updateState(home) { it.copy(choice = PushChoice.OFF) }
            assertFalse(viewModel.areNotificationsOn)
        }

    @Test
    fun `the deletion of a connection turns off each profile that uses it`() =
        runTest {
            val viewModel = page()
            listOf(home, work).forEach(::useIn)

            viewModel.deleteConnection()

            assertEquals(listOf(LOCAL), settings.connections.value)
            assertNull(settings.choiceOf(work).connection)
            assertEquals(AssistantState.Off, viewModel.state.value)
        }

    @Test
    fun `the page says that the chats are gone until the user saw it`() =
        runTest {
            val viewModel = page()
            useIn(home)

            viewModel.deleteChats()

            assertEquals(listOf(home), deleted)
            assertEquals(AssistantNotice.ChatsDeleted, viewModel.notice)

            viewModel.forgetNotice()

            assertNull(viewModel.notice)
        }

    @Test
    fun `a failure of the storage is no success`() =
        runTest {
            val viewModel = page()
            useIn(home)
            val failed = AssistantNotice.Failed(StackError.StorageFailed)

            deletion = Outcome.Failure(StackError.StorageFailed)
            viewModel.deleteChats()
            assertEquals(failed, viewModel.notice)
            viewModel.forgetNotice()

            settings.error = StackError.StorageFailed
            viewModel.keepChats(false)
            assertEquals(failed, viewModel.notice)
        }

    private fun useIn(profile: ProfileId) = settings.choose(profile, AssistantChoice(CLOUD.id))

    private fun TestScope.page(): AssistantViewModel {
        val viewModel =
            AssistantViewModel(
                own = FakeProfileStore(SAMPLE_PROFILE).own(),
                settings = settings,
                notifications = ShownNotifications(display, notifications),
            ) { profile ->
                deleted += profile
                deletion
            }
        viewModel.state.launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
        return viewModel
    }
}
