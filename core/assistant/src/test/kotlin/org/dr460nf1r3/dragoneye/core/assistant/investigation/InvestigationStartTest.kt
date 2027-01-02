package org.dr460nf1r3.dragoneye.core.assistant.investigation

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.assistant.CONNECTION
import org.dr460nf1r3.dragoneye.core.assistant.HOUR
import org.dr460nf1r3.dragoneye.core.assistant.NOW
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.alert
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.InvestigationChoice
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.AlertNotification
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.Investigation
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.ProfileInvestigations
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAssistantSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeInvestigationQueue
import org.dr460nf1r3.dragoneye.testing.fakes.FakeInvestigationStore
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.Duration

class InvestigationStartTest {
    private val settings = FakeAssistantSettings(CONNECTION)
    private val store = FakeInvestigationStore()
    private val queue = FakeInvestigationQueue()
    private val clock = FakeClock(NOW)
    private val start = InvestigationStart(settings = settings, store = store, queue = queue, clock = clock)
    private val disk = alert("DiskFull")

    @Before
    fun turnOn() {
        choose()
    }

    @Test
    fun `a new alert starts work, which waits in the store before the queue has it`() =
        runTest {
            show("node", disk)

            assertEquals(listOf("node"), started())
            val work = Investigation(alerts = listOf(disk), queuedAt = NOW, state = InvestigationState.Waiting)
            assertEquals(ProfileInvestigations(mapOf(NotificationKey("node") to work), listOf(NOW)), stored())
        }

    @Test
    fun `each choice that is off starts nothing`() =
        runTest {
            settings.choose(PROFILE.id, AssistantChoice(CONNECTION.id))
            show("off", disk)
            settings.choose(PROFILE.id, AssistantChoice(investigation = ON))
            show("no model", disk)
            choose()
            start.onShown(OTHER, listOf(notification("other", disk)))

            assertEquals(emptyList<String>(), started())
            assertEquals(ProfileInvestigations(), stored())
        }

    @Test
    fun `only the severity of the new alerts counts`() =
        runTest {
            val all = listOf("critical", "warning", "info", "unknown")
            val expected =
                mapOf(
                    AlertSeverity.CRITICAL to all.take(1),
                    AlertSeverity.WARNING to all.take(2),
                    AlertSeverity.OTHER to all,
                )
            expected.forEach { (from, names) ->
                choose(ON.copy(from = from, mostInOneHour = 10))
                queue.started.clear()
                clock.pass(HOUR)
                all.forEach { show("$from-$it", alert("A", severity = it)) }
                assertEquals(names.map { "$from-$it" }, started())
            }

            queue.started.clear()
            clock.pass(HOUR)
            choose(ON.copy(from = AlertSeverity.CRITICAL))
            show("old and new", disk, alert("Load", severity = "info"), fresh = listOf("Load-a"))
            assertEquals(emptyList<String>(), started())
        }

    @Test
    fun `another new alert of the group waits for 15 minutes`() =
        runTest {
            show("node", disk)
            clock.pass(Duration.ofMinutes(15) - Duration.ofSeconds(1))
            show("node", disk, alert("Web"), fresh = listOf("Web-a"))
            assertEquals(1, started().size)

            clock.pass(Duration.ofSeconds(1))
            show("node", disk, alert("Load"), fresh = listOf("Load-a"))

            assertEquals(listOf("node", "node"), started())
            val work = stored().groups.getValue(NotificationKey("node"))
            assertEquals(listOf("DiskFull", "Load"), work.alerts.map { it.name })
        }

    /** It comes back as new after the user took a silence back. */
    @Test
    fun `the same alert is investigated again only after it started again`() =
        runTest {
            show("node", disk)
            clock.pass(HOUR)
            show("node", disk)
            assertEquals(1, started().size)

            show("node", disk.copy(startedAt = NOW))
            assertEquals(2, started().size)
        }

    @Test
    fun `the limit of one hour takes the worst alerts first and forgets old starts`() =
        runTest {
            choose(ON.copy(mostInOneHour = 3))
            show("a", disk)
            clock.pass(Duration.ofMinutes(30))
            val warnings = listOf("b", "c").map { notification(it, alert("A", severity = "warning")) }
            start.onShown(PROFILE, warnings + notification("d", disk))
            assertEquals(listOf("a", "b", "d"), started().sorted())

            clock.pass(Duration.ofMinutes(30))
            listOf("e", "f").forEach { show(it, disk) }
            assertEquals(listOf("a", "b", "d", "e"), started().sorted())
            assertEquals(3, stored().starts.size)
        }

    /** The user can correct the time of the phone. */
    @Test
    fun `a clock that goes back does not stop the investigations`() =
        runTest {
            choose(ON.copy(mostInOneHour = 1))
            show("a", disk)
            clock.pass(Duration.ofDays(-1))
            show("a", alert("Web"))

            assertEquals(listOf("a", "a"), started())
        }

    @Test
    fun `two refreshes at the same time start one investigation`() =
        runTest {
            List(5) { launch { show("node", disk) } }.forEach { it.join() }

            assertEquals(listOf("node"), started())
        }

    /** Nobody would know of the work, so each refresh could start it again. */
    @Test
    fun `a full storage starts nothing`() =
        runTest {
            store.error = StackError.StorageFailed

            show("node", disk)

            assertEquals(emptyList<String>(), started())
        }

    @Test
    fun `the end of a group ends its work`() =
        runTest {
            start.onGone(PROFILE, setOf(NotificationKey("node")))

            assertEquals(listOf(PROFILE.id to NotificationKey("node")), queue.cancelled)
        }

    private fun choose(investigation: InvestigationChoice = ON) =
        settings.choose(PROFILE.id, AssistantChoice(CONNECTION.id, investigation = investigation))

    private suspend fun show(
        group: String,
        vararg alerts: Alert,
        fresh: List<String> = alerts.map { it.fingerprint.value },
    ) = start.onShown(PROFILE, listOf(notification(group, *alerts, fresh = fresh)))

    private fun notification(
        group: String,
        vararg alerts: Alert,
        fresh: List<String> = alerts.map { it.fingerprint.value },
    ) = AlertNotification(
        key = NotificationKey(group),
        labels = mapOf("group" to group),
        alerts = alerts.toList(),
        delivery = Delivery.SOUND,
        isUpdateOnly = false,
        fresh = alerts.map { it.fingerprint }.filter { it.value in fresh }.toSet(),
    )

    private fun started() = queue.started.map { (_, group) -> group.value }

    private suspend fun stored() = store.state(PROFILE.id).first()

    private companion object {
        val ON = InvestigationChoice(isOn = true)
        val OTHER: Profile = PROFILE.copy(id = ProfileId("other"))
    }
}
