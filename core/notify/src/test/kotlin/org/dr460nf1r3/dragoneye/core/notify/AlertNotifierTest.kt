package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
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
    private var zone: ZoneId = ZoneOffset.UTC
    private val notifier = AlertNotifier(source = source, store = store, display = display, clock = CLOCK) { zone }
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
            val notifier = AlertNotifier(source = slow, store = store, display = display, clock = CLOCK) { zone }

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

    /** The app keeps no state here, so the alerts come when the user permits the notifications. */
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

            notifier.refresh(SAMPLE_PROFILE, message().copy(isComplete = false))
            assertEquals(StackError.Unreachable to Delivery.SOUND, display.unreadable)
        }

    @Test
    fun `a message that is not complete accepts each alert`() =
        runTest {
            source.groups += group(disk, alert("Web"))

            notifier.refresh(SAMPLE_PROFILE, message(firing = "Web"))
            notifier.refresh(SAMPLE_PROFILE, message(firing = "Web").copy(isComplete = false))

            val notifications = display.plans.map { it.show.single() }
            assertEquals(listOf(1, 2), notifications.map { it.alerts.size })
            val state = store.state(SAMPLE_PROFILE.id).first()
            assertEquals(1, state.shown.size)
        }

    private fun message(
        firing: String? = null,
        resolved: String? = null,
    ) = PushMessage(
        device = DeviceId("device"),
        firing = listOfNotNull(firing?.let(::Fingerprint)),
        resolved = listOfNotNull(resolved?.let(::Fingerprint)),
    )
}
