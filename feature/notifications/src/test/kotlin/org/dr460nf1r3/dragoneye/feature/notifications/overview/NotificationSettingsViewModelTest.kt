package org.dr460nf1r3.dragoneye.feature.notifications.overview

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.core.notify.SeverityRule
import org.dr460nf1r3.dragoneye.feature.notifications.NTFY
import org.dr460nf1r3.dragoneye.feature.notifications.POLLED
import org.dr460nf1r3.dragoneye.feature.notifications.PUSHED
import org.dr460nf1r3.dragoneye.feature.notifications.SUNUP
import org.dr460nf1r3.dragoneye.feature.notifications.SettingsEnvironment
import org.dr460nf1r3.dragoneye.feature.notifications.profile.Distributors
import org.dr460nf1r3.dragoneye.feature.notifications.profile.PushStatus
import org.dr460nf1r3.dragoneye.feature.notifications.profile.Receivers
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_ACCOUNT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class NotificationSettingsViewModelTest {
    @get:Rule
    val main = MainDispatcher(UnconfinedTestDispatcher())

    private var environment = SettingsEnvironment()
    private var viewModel = environment.open()
    private val content get() = viewModel.state.value as NotificationSettingsState.Content
    private val profile get() = checkNotNull(content.profile)

    @Test
    fun `the screen has the settings of the active profile`() =
        runTest {
            environment = SettingsEnvironment(POLLED, PUSHED.copy(id = WORK.id, name = "Work"))
            environment.store.updateState(WORK.id) { it.copy(choice = PushChoice.FCM, receivers = setOf("mail")) }
            open()
            assertEquals("Home", profile.name)
            assertEquals(PushStatus.Polling(15), profile.status)

            environment.profiles.activate(WORK.id)
            viewModel.choose(PushChoice.OFF)
            viewModel.choosePeriod(60)
            assertNull("the screen belongs to the other profile", content.profile)
            open()

            assertEquals("Work", profile.name)
            assertEquals(PushChoice.FCM, profile.choice)
            assertEquals(setOf("mail"), profile.chosenReceivers)
            assertEquals(PushWay.entries.toSet(), profile.ways)
        }

    @Test
    fun `the rules are there without a profile`() =
        runTest {
            environment = SettingsEnvironment(profiles = emptyArray())
            environment.appLock.setEnabled(true)
            open()

            assertNull(content.profile)
            assertEquals(true, content.rules.isAppLockEnabled)

            val rule = SeverityRule(usual = Delivery.SILENT, quiet = Delivery.NONE)
            viewModel.changeRules { it.copy(severities = mapOf(AlertSeverity.WARNING to rule)) }

            assertEquals(mapOf(AlertSeverity.WARNING to rule), content.rules.rules.severities)
            assertEquals(0, environment.changes)
        }

    @Test
    fun `a watch that gets the app has its setting while the screen is open`() =
        runTest {
            open()
            assertEquals(false, content.rules.hasWatch)

            environment.surfaces.update { it.copy(hasWatch = true) }

            assertEquals(true, content.rules.hasWatch)
        }

    @Test
    fun `the registration follows a saved change`() =
        runTest {
            val seen = mutableListOf<ProfileNotifications>()
            environment.onChanged += { seen += runBlocking { environment.store.state(PUSHED.id).first() } }
            open()

            viewModel.choose(PushChoice.UNIFIED_PUSH)

            assertEquals(listOf(ProfileNotifications(choice = PushChoice.UNIFIED_PUSH)), seen)
        }

    @Test
    fun `the user chooses a distributor`() =
        runTest {
            open()
            assertNull(profile.distributors.current)

            viewModel.chooseDistributor(SUNUP)

            assertEquals(SUNUP, profile.distributors.current)
            assertEquals(1, environment.changes)
        }

    @Test
    fun `a distributor that is installed later appears when the user comes back`() =
        runTest {
            environment = SettingsEnvironment(installed = emptyList())
            open()
            assertEquals(emptyList<Any>(), profile.distributors.installed)

            environment.distributors.installed += NTFY
            viewModel.refresh()

            assertEquals(Distributors(installed = listOf(NTFY), current = null), profile.distributors)
            assertEquals(0, environment.changes)
        }

    @Test
    fun `another period does not need a registration`() =
        runTest {
            environment = SettingsEnvironment(POLLED)
            open()

            viewModel.choosePeriod(60)

            assertEquals(PushStatus.Polling(60), profile.status)
            assertEquals(60, profile.pollingMinutes)
            assertEquals(0, environment.changes)
        }

    @Test
    fun `the last receiver that goes away gives all of them`() =
        runTest {
            open()
            viewModel.toggleReceiver("mail")
            viewModel.toggleReceiver("pager")
            assertEquals(setOf("mail", "pager"), profile.chosenReceivers)

            viewModel.toggleReceiver("mail")
            assertEquals(setOf("pager"), profile.chosenReceivers)

            viewModel.toggleReceiver("pager")
            assertEquals(emptySet<String>(), profile.chosenReceivers)

            viewModel.toggleReceiver("mail")
            viewModel.chooseAllReceivers()
            assertEquals(emptySet<String>(), profile.chosenReceivers)
            assertEquals("The relay does not know the receivers", 0, environment.changes)
        }

    @Test
    fun `the receivers load again after an error`() =
        runTest {
            environment.alerts.error = StackError.SignedOut
            open()
            assertEquals(Receivers.Failed(StackError.SignedOut), profile.receivers)

            environment.alerts.error = null
            environment.alerts.receivers += "pager"
            viewModel.refresh()

            assertEquals(Receivers.Loaded(listOf("default", "pager")), profile.receivers)
        }

    @Test
    fun `other matchers register the phone again after they are saved`() =
        runTest {
            val matchers = listOf(LabelMatcher(name = "team", value = "db"))
            val seen = mutableListOf<List<LabelMatcher>>()
            environment.onChanged += { seen += runBlocking { environment.store.state(PUSHED.id).first() }.matchers }
            open()

            viewModel.changeMatchers(matchers)

            assertEquals(listOf(matchers), seen)
            assertEquals(matchers, profile.matchers)
        }

    /** A profile without a relay still has the account until the next registration. */
    @Test
    fun `the limits of the operator only belong to a profile with a relay`() =
        runTest {
            environment = SettingsEnvironment(POLLED, PUSHED.copy(id = WORK.id))
            listOf(POLLED.id, WORK.id).forEach { id ->
                environment.store.updateState(id) { it.copy(account = SAMPLE_ACCOUNT) }
            }
            open()
            assertNull(profile.account)

            environment.profiles.activate(WORK.id)
            open()
            assertEquals(SAMPLE_ACCOUNT, profile.account)
        }

    @Test
    fun `another attempt only starts the registration`() =
        runTest {
            open()
            viewModel.registerAgain()

            assertEquals(1, environment.changes)
            assertEquals(ProfileNotifications(), environment.store.state(PUSHED.id).first())
        }

    @Test
    fun `a full disk is an answer for each change and starts no registration`() =
        runTest {
            open()
            environment.store.error = StackError.StorageFailed
            val changes =
                listOf<() -> Unit>(
                    { viewModel.choose(PushChoice.OFF) },
                    { viewModel.choosePeriod(60) },
                    { viewModel.toggleReceiver("mail") },
                    { viewModel.changeMatchers(emptyList()) },
                    { viewModel.changeRules { it.copy(areLockScreenActionsEnabled = true) } },
                )

            changes.forEach { change ->
                change()
                assertEquals(StackError.StorageFailed, content.problem)
                viewModel.forgetProblem()
                assertNull(content.problem)
            }
            assertEquals(PushChoice.AUTOMATIC, profile.choice)
            assertEquals(0, environment.changes)
        }

    private fun TestScope.open() {
        viewModel = environment.open()
        val scope: CoroutineScope = backgroundScope
        scope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        viewModel.refresh()
    }

    private companion object {
        val WORK = PUSHED.copy(id = ProfileId("work"))
    }
}
