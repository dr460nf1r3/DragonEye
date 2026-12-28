package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPlanTest {
    private val disk = alert("Disk")
    private val load = alert("Load", severity = "warning")

    @Test
    fun `a group has one notification with its worst alert first`() {
        val plan = plan(group(load, disk), group(alert("Web"), name = "web"))

        val (node, web) = plan.show
        assertEquals(listOf("Disk", "Load"), node.alerts.map { it.fingerprint.value })
        assertEquals(AlertSeverity.CRITICAL, node.severity)
        assertEquals(mapOf("job" to "node"), node.labels)
        assertEquals(Delivery.SOUND, node.delivery)
        assertFalse(node.key == web.key)
    }

    /** Alertmanager has a group for each receiver, and the operator needs one notification. */
    @Test
    fun `the same group of two receivers is one notification`() {
        val plan = plan(group(disk), group(disk, load, receiver = "mail"))

        assertEquals(listOf(disk, load), plan.show.single().alerts)
    }

    @Test
    fun `an alert that did not change makes no noise`() {
        val shown = plan(group(disk)).shown

        val again = plan(group(disk), shown = shown)

        assertEquals(NotificationPlan(show = emptyList(), cancel = emptySet(), shown = shown), again)
    }

    @Test
    fun `an alert that fires again is new`() {
        val shown = plan(group(disk)).shown

        val plan = plan(group(disk.copy(startedAt = NOW.plusSeconds(60))), shown = shown)

        assertEquals(Delivery.SOUND, plan.show.single().delivery)
        assertFalse(plan.show.single().isUpdateOnly)
    }

    @Test
    fun `only a new alert decides about the sound`() {
        val shown = plan(group(disk)).shown

        val plan = plan(group(disk, alert("Info", severity = "info")), shown = shown)

        val notification = plan.show.single()
        assertEquals(2, notification.alerts.size)
        assertEquals(Delivery.SILENT, notification.delivery)
    }

    /** The user can have removed the notification, and the end of another alert must not bring it back. */
    @Test
    fun `the end of one alert only changes a notification that is still there`() {
        val shown = plan(group(disk, load)).shown

        val plan = plan(group(load), shown = shown)

        assertEquals(listOf(load), plan.show.single().alerts)
        assertEquals(Delivery.SILENT, plan.show.single().delivery)
        assertTrue(plan.show.single().isUpdateOnly)
    }

    @Test
    fun `the notification goes when the last alert ends or is silenced`() {
        val shown = plan(group(disk)).shown

        val silenced = plan(group(disk.copy(state = AlertState.SILENCED)), shown = shown)

        assertEquals(NotificationPlan(emptyList(), cancel = shown.keys, shown = emptyMap()), plan(shown = shown))
        assertEquals(plan(shown = shown), silenced.copy(waiting = emptySet()))
        assertEquals("It is new after the silence", 1, plan(group(disk), shown = silenced.shown).show.size)
    }

    /** The relay only gets the alerts that the routes of Alertmanager send to it. */
    @Test
    fun `a push does not show an alert that the relay did not name`() {
        val plan = plan(group(disk, load), scope = RefreshScope.naming(setOf(load.fingerprint)))

        assertEquals(listOf(load), plan.show.single().alerts)
        assertEquals(
            "A later push can name it",
            listOf(disk, load),
            plan(group(disk, load), shown = plan.shown).show[0].alerts,
        )
    }

    @Test
    fun `a push that repeats an alert shows it again without a sound`() {
        val shown = plan(group(disk)).shown

        val plan = plan(group(disk), shown = shown, scope = RefreshScope.naming(setOf(disk.fingerprint)))

        assertEquals(Delivery.SILENT, plan.show.single().delivery)
        assertFalse(plan.show.single().isUpdateOnly)
    }

    /** Quiet hours can hide an alert. It must not count as shown, or nobody sees it in the morning. */
    @Test
    fun `an alert without a notification stays new`() {
        val hidden = plan(group(disk, load)) { if (it == AlertSeverity.WARNING) Delivery.NONE else Delivery.SOUND }
        assertEquals(listOf(disk), hidden.show.single().alerts)

        val morning = plan(group(disk, load), shown = hidden.shown)
        assertEquals(Delivery.SOUND, morning.show.single().delivery)
        assertFalse(morning.show.single().isUpdateOnly)
    }

    /** The state is a file without encryption, and the labels are content of the stack. */
    @Test
    fun `the key of a group does not show its labels`() {
        val keys = plan(group(disk)).shown.keys

        assertFalse("$keys", "node" in "$keys" || "job" in "$keys")
        val one = AlertGroup(mapOf("a" to "1", "b" to "2"), receiver = null, alerts = listOf(disk))
        val same = AlertGroup(mapOf("b" to "2", "a" to "1"), receiver = null, alerts = listOf(disk))
        val other = AlertGroup(mapOf("a" to "1\",b=\"2"), receiver = null, alerts = listOf(disk))
        assertEquals(plan(one).shown.keys, plan(same).shown.keys)
        assertFalse(plan(one).shown.keys == plan(other).shown.keys)
    }

    private fun plan(
        vararg groups: AlertGroup,
        shown: ShownAlerts = emptyMap(),
        scope: RefreshScope = RefreshScope.Everything(),
        deliveryOf: (AlertSeverity) -> Delivery = { NotificationRules().deliveryOf(it, NOW.atZone(BERLIN)) },
    ) = planNotifications(groups = groups.toList(), shown = shown, scope = scope, deliveryOf = deliveryOf)
}
