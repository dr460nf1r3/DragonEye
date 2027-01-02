package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.loginName
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.data.alertmanager.ProxyAlertSource
import org.dr460nf1r3.dragoneye.data.relay.HttpRelayAccountSource
import org.dr460nf1r3.dragoneye.data.relay.RelayDeviceRegistry
import org.dr460nf1r3.dragoneye.testing.fakes.FakeInvestigationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakePushTransport
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRefreshQueue
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.NtfyPhone
import org.dr460nf1r3.dragoneye.testing.stack.StackAlert
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.dr460nf1r3.dragoneye.testing.stack.signInToStack
import org.dr460nf1r3.dragoneye.testing.stack.stackAuthentication
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.ZoneOffset

/** The way of an alert from Alertmanager through the relay and ntfy to the notification. Only Android is a fake. */
class AlertToNotificationStackTest {
    private val clock = Clock.systemUTC()
    private val profile = TestStack.profile.copy(login = LoginMethod.Password)
    private val profiles = FakeProfileStore(profile)
    private val store = FakeNotificationStore()
    private val authentication = stackAuthentication()
    private val registry = RelayDeviceRegistry(authentication.relayHttp)
    private val transport = FakePushTransport(PushWay.UNIFIED_PUSH)
    private val registrar =
        PushRegistrar(
            profiles = profiles,
            store = store,
            registry = registry,
            accounts = HttpRelayAccountSource(authentication.relayHttp),
            transports = setOf(transport),
        )
    private val queue = FakeRefreshQueue()
    private val inbox =
        PushInbox(
            profiles = profiles,
            store = store,
            registry = registry,
            queue = queue,
            clock = clock,
            logger = FakeLogger(),
        )
    private val display = FakeNotificationDisplay()
    private val source = ProxyAlertSource(authentication.http, ParserThreads())
    private val shown =
        ShownNotifications(
            store = store,
            display = display,
            profiles = profiles,
            isSignedIn = { authentication.sessions.loginName(it) != null },
        )
    private val notifier =
        AlertNotifier(
            source = source,
            shown = shown,
            clock = clock,
            investigations = FakeInvestigationStore(),
            listener = { _, _ -> },
        ) { ZoneOffset.UTC }
    private val phone = NtfyPhone()
    private val alert = StackAlert(mapOf("severity" to "critical"))

    @After
    fun resolve() {
        alert.resolve()
    }

    @Test
    fun `an alert becomes a notification, and its end removes it`() =
        runTest {
            authentication.signInToStack(profile)
            registrar.sync()
            assertEquals(setOf(profile.id), transport.registered.keys)
            inbox.onEndpoint(profile.id, phone.endpoint)
            assertNull(state().problem)
            assertNotNull(state().registeredAt)

            alert.fire()
            val print = eventually(read = { alert.fingerprint()?.let(::Fingerprint) }) { true }
            inbox.onMessage(eventually(read = { phone.messageAbout(print) { it.firing } }) { true })
            refresh()
            assertEquals(Delivery.SOUND, notificationOf(print)?.delivery)
            assertTrue(print in shown())

            alert.resolve()
            inbox.onMessage(eventually(read = { phone.messageAbout(print) { it.resolved } }) { true })
            refresh()
            assertFalse(print in shown())

            registrar.leave(profile)
            assertNull(state().device)
        }

    private suspend fun state() = store.state(profile.id).first()

    private fun shown(): List<Fingerprint> {
        val groups = display.plans.last().shown
        return groups.values.flatMap { it.keys }
    }

    private suspend fun refresh() {
        val (_, message) = queue.refreshes.last()
        notifier.refresh(profile, message).expectSuccess()
    }

    private fun notificationOf(print: Fingerprint) =
        display.plans
            .last()
            .show
            .find { group -> group.alerts.any { it.fingerprint == print } }
}
