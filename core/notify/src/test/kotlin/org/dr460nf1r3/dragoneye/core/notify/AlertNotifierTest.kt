package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.dr460nf1r3.dragoneye.core.alerts.AlertScope
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeInvestigationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_ACCOUNT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

class AlertNotifierTest {
    private val source = FakeAlertSource()
    private val store = FakeNotificationStore()
    private val display = FakeNotificationDisplay()
    private val shown =
        ShownNotifications(
            store = store,
            display = display,
            profiles = FakeProfileStore(SAMPLE_PROFILE),
            isSignedIn = { true },
        )
    private var zone: ZoneId = ZoneOffset.UTC
    private val notifier = notifierOf(source)
    private val disk = alert("Disk")

    @Test
    fun `shows a new alert once`() =
        runTest {
            source.groups += group(disk)

            repeat(times = 2) { assertEquals(Outcome.Success(Unit), notifier.refresh(SAMPLE_PROFILE)) }

            assertEquals(listOf(1, 0), display.plans.map { it.show.size })
        }

    /** The worker and a push can come at the same time. */
    @Test
    fun `two refreshes at the same time show an alert once`() =
        runTest {
            source.groups += group(disk)
            val slow =
                object : AlertSource by source {
                    override suspend fun groups(profile: Profile) = source.groups(profile).also { yield() }
                }
            val notifier = notifierOf(slow)

            List(5) { launch { notifier.refresh(SAMPLE_PROFILE) } }.forEach { it.join() }

            assertEquals(1, display.plans.sumOf { it.show.size })
        }

    @Test
    fun `shows only the receivers that the user chose`() =
        runTest {
            store.updateState(SAMPLE_PROFILE.id) { it.copy(receivers = setOf("phone")) }
            source.groups += listOf(group(disk, name = "a"), group(alert("Web"), name = "b", receiver = "phone"))

            notifier.refresh(SAMPLE_PROFILE)

            assertEquals(
                mapOf("job" to "b"),
                display.plans
                    .single()
                    .show
                    .single()
                    .labels,
            )
        }

    @Test
    fun `shows only alerts that match all matchers of the profile`() =
        runTest {
            val matchers =
                listOf(
                    LabelMatcher(name = "severity", value = "critical"),
                    LabelMatcher(name = "alertname", value = "Web", operation = LabelMatcher.Operation.NOT_EQUALS),
                )
            store.updateState(SAMPLE_PROFILE.id) { it.copy(matchers = matchers) }
            val info = alert("Load", severity = "info")
            source.groups += listOf(group(disk, info, alert("Web")), group(info, name = "b"))
            val named = RefreshScope.Alerts(setOf(disk, info).map { it.fingerprint }.toSet())

            listOf(RefreshScope.Everything(), named).forEach { scope ->
                store.updateState(SAMPLE_PROFILE.id) { it.copy(shown = emptyMap()) }
                notifier.refresh(SAMPLE_PROFILE, scope)
            }

            assertEquals(List(2) { listOf("Disk") }, shownNames())
        }

    /** The app then reads all alerts from Alertmanager, which knows nothing of the limits. */
    @Test
    fun `a message that stands for more than 100 alerts shows only the alerts of the scope`() =
        runTest {
            limitTo("Disk")
            source.groups += listOf(group(disk, alert("Web")), group(alert("Load"), name = "b"))

            notifier.refresh(SAMPLE_PROFILE, RefreshScope.Everything(isAnnounced = true))

            assertEquals(listOf(listOf("Disk")), shownNames())
        }

    /** The relay already checked it, and the account of the phone can be older than a change of the operator. */
    @Test
    fun `an alert that the relay names is not hidden by an old scope`() =
        runTest {
            limitTo("Disk")
            val web = alert("Web")
            source.groups += group(web)

            notifier.refresh(SAMPLE_PROFILE, RefreshScope.Alerts(setOf(web.fingerprint)))

            assertEquals(listOf(listOf("Web")), shownNames())
        }

    private suspend fun limitTo(name: String) {
        val scope = AlertScope(listOf(listOf(LabelMatcher(name = "alertname", value = name))))
        store.updateState(SAMPLE_PROFILE.id) { it.copy(account = SAMPLE_ACCOUNT.copy(scope = scope)) }
    }

    private fun shownNames() =
        display.plans.map { plan -> plan.show.flatMap { it.alerts }.map { it.labels["alertname"] } }

    /** The alerts come when the user permits the notifications. */
    @Test
    fun `without the permission an alert stays new`() =
        runTest {
            source.groups += group(disk)
            display.isPermitted = false
            assertEquals(Outcome.Success(Unit), notifier.refresh(SAMPLE_PROFILE))
            assertEquals(0, display.plans.size)

            display.isPermitted = true
            notifier.refresh(SAMPLE_PROFILE)

            val plan = display.plans.single()
            assertEquals(1, plan.show.size)
        }

    @Test
    fun `uses the time of the place where the phone is now`() =
        runTest {
            val rule = SeverityRule(usual = Delivery.SOUND, quiet = Delivery.SILENT)
            val morning = QuietHours(start = LocalTime.of(6, 30), end = LocalTime.of(8, 0))
            store.updateRules { NotificationRules(mapOf(AlertSeverity.CRITICAL to rule), morning) }
            source.groups += group(disk)
            notifier.refresh(SAMPLE_PROFILE)

            zone = BERLIN
            source.groups += group(alert("Web"), name = "web")
            notifier.refresh(SAMPLE_PROFILE)

            assertEquals(listOf(Delivery.SOUND, Delivery.SILENT), display.plans.map { it.show.single().delivery })
        }

    /** The alert can be the one that says why the stack does not answer. */
    @Test
    fun `says that there is an alert when it cannot read it`() =
        runTest {
            source.error = StackError.Unreachable

            assertEquals(
                Outcome.Failure(StackError.Unreachable),
                notifier.refresh(SAMPLE_PROFILE, message(firing = "Disk")),
            )
            assertEquals(StackError.Unreachable to Delivery.SOUND, display.unreadable)

            source.error = null
            notifier.refresh(SAMPLE_PROFILE, message(firing = "Disk"))
            assertNull(display.unreadable)
        }

    @Test
    fun `is quiet when it cannot read alerts of which it knows nothing new`() =
        runTest {
            source.groups += group(disk)
            notifier.refresh(SAMPLE_PROFILE)
            source.error = StackError.Unreachable

            notifier.refresh(SAMPLE_PROFILE)
            notifier.refresh(SAMPLE_PROFILE, message(firing = "Disk"))
            notifier.refresh(SAMPLE_PROFILE, message(resolved = "Disk"))
            assertNull(display.unreadable)

            notifier.refresh(SAMPLE_PROFILE, message(isComplete = false))
            assertEquals(StackError.Unreachable to Delivery.SOUND, display.unreadable)
        }

    @Test
    fun `a message that is not complete accepts each alert`() =
        runTest {
            source.groups += group(disk, alert("Web"))

            notifier.refresh(SAMPLE_PROFILE, message(firing = "Web"))
            notifier.refresh(SAMPLE_PROFILE, message(firing = "Web", isComplete = false))

            val notifications = display.plans.map { it.show.single() }
            assertEquals(listOf(1, 2), notifications.map { it.alerts.size })
            val state = store.state(SAMPLE_PROFILE.id).first()
            assertEquals(1, state.shown.size)
        }

    /** A profile with a relay never polls, so only the next push can bring the alert. */
    @Test
    fun `an alert whose push failed comes with the push of another group`() =
        runTest {
            source.groups += listOf(group(disk), group(alert("Web"), name = "web"))
            source.error = StackError.Unreachable
            notifier.refresh(SAMPLE_PROFILE, message(firing = "Disk"))

            source.error = null
            notifier.refresh(SAMPLE_PROFILE, message(firing = "Web"))

            assertEquals(listOf("Disk", "Web"), display.shownNames())
        }

    @Test
    fun `an alert that is not shown at night comes with the first push of the morning`() =
        runTest {
            val rule = SeverityRule(usual = Delivery.SOUND, quiet = Delivery.NONE)
            val night = QuietHours(start = LocalTime.of(22, 0), end = LocalTime.of(6, 30))
            store.updateRules { NotificationRules(mapOf(AlertSeverity.CRITICAL to rule), night) }
            source.groups += listOf(group(disk), group(alert("Web"), name = "web"))
            notifier.refresh(SAMPLE_PROFILE, message(firing = "Disk"))
            assertEquals(emptyList<String>(), display.shownNames())

            zone = BERLIN
            notifier.refresh(SAMPLE_PROFILE, message(firing = "Web"))

            assertEquals(listOf("Disk", "Web"), display.shownNames())
        }

    /** The refresh removes the notification about the error, so it must show what that one was about. */
    @Test
    fun `the refresh after an action shows the alert that the app could not read`() =
        runTest {
            source.groups += group(disk)
            source.error = StackError.Unreachable
            notifier.refresh(SAMPLE_PROFILE, message(firing = "Disk"))

            source.error = null
            notifier.refresh(SAMPLE_PROFILE, message())

            assertNull(display.unreadable)
            assertEquals(listOf("Disk"), display.shownNames())
        }

    @Test
    fun `an alert that ended while it waited is forgotten`() =
        runTest {
            source.error = StackError.Unreachable
            notifier.refresh(SAMPLE_PROFILE, message(firing = "Disk"))
            source.error = null
            notifier.refresh(SAMPLE_PROFILE, message(resolved = "Disk"))
            source.groups += group(disk)

            notifier.refresh(SAMPLE_PROFILE, message())

            assertEquals(emptyList<String>(), display.shownNames())
        }

    /** The silence of another person can end before the alert does, and the user never saw it. */
    @Test
    fun `an alert that is silenced while it waits comes after the silence`() =
        runTest {
            source.groups += group(disk.copy(state = AlertState.SILENCED))
            notifier.refresh(SAMPLE_PROFILE, message(firing = "Disk"))
            source.groups[0] = group(disk)

            notifier.refresh(SAMPLE_PROFILE, message())
            assertEquals(listOf("Disk"), display.shownNames())

            notifier.refresh(SAMPLE_PROFILE, message())
            assertEquals("It waits no longer", emptyList<String>(), display.shownNames())
        }

    @Test
    fun `a failure after lost messages makes the next refresh complete`() =
        runTest {
            source.groups += group(disk)
            source.error = StackError.Unreachable
            notifier.refresh(SAMPLE_PROFILE, RefreshScope.Everything())
            assertNull(display.unreadable)

            source.error = null
            notifier.refresh(SAMPLE_PROFILE, message())

            assertEquals(listOf("Disk"), display.shownNames())
        }

    @Test
    fun `an alert that arrives without the permission comes with a later push`() =
        runTest {
            source.groups += group(disk)
            display.isPermitted = false
            notifier.refresh(SAMPLE_PROFILE, message(firing = "Disk"))

            display.isPermitted = true
            notifier.refresh(SAMPLE_PROFILE, message(firing = "Web"))

            assertEquals(listOf("Disk"), display.shownNames())
        }

    /** The state would grow without an end if the user never gives the permission. */
    @Test
    fun `too many waiting alerts are all alerts`() =
        runTest {
            display.isPermitted = false
            repeat(PushMessage.MAX_ALERTS) { notifier.refresh(SAMPLE_PROFILE, message(firing = "A$it")) }
            assertEquals(RefreshScope.naming(List(PushMessage.MAX_ALERTS) { Fingerprint("A$it") }.toSet()), waiting())

            notifier.refresh(SAMPLE_PROFILE, message(firing = "One more"))

            assertEquals(RefreshScope.Everything(), waiting())
        }

    /** Another attempt would only repeat the sound, and it cannot make the disk bigger. */
    @Test
    fun `a full disk does not stop the notification or repeat it`() =
        runTest {
            store.error = StackError.StorageFailed
            source.groups += group(disk)

            assertEquals(Outcome.Success(Unit), notifier.refresh(SAMPLE_PROFILE, message(firing = "Disk")))

            assertEquals(listOf("Disk"), display.shownNames())
        }

    private fun notifierOf(source: AlertSource) =
        AlertNotifier(
            source = source,
            shown = shown,
            clock = CLOCK,
            investigations = FakeInvestigationStore(),
            listener = { _, _ -> },
        ) { zone }

    private suspend fun waiting() = store.state(SAMPLE_PROFILE.id).first().waiting

    private fun FakeNotificationDisplay.shownNames() =
        plans
            .last()
            .show
            .flatMap { it.alerts }
            .map { it.fingerprint.value }

    private fun message(
        firing: String? = null,
        resolved: String? = null,
        isComplete: Boolean = true,
    ) = PushMessage(
        device = DeviceId("device"),
        firing = listOfNotNull(firing?.let(::Fingerprint)),
        resolved = listOfNotNull(resolved?.let(::Fingerprint)),
        isComplete = isComplete,
    ).scope
}
