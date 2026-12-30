package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity.CRITICAL
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity.INFO
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity.WARNING
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

private val HALF_AN_HOUR = Duration.ofMinutes(30)

class WatchOverviewTest {
    @Test
    fun `the profile with the worst alert is first, and the others keep their order`() {
        val data = dataOf(item("d"), item("c", WARNING to 9), item("b"), item("a", INFO to 1), item("e", CRITICAL to 1))

        val order = data.order()

        assertEquals(listOf("e", "c", "a", "b", "d"), order)
        assertEquals(order, PhoneData.Alerts(data.profiles.reversed()).order())
    }

    @Test
    fun `the counts are the sum of all profiles, the worst severity first`() {
        val data = dataOf(item("a", WARNING to 2), item("b", CRITICAL to 1, WARNING to 3))

        val counts = data.overviewAt(NOW).counts

        assertEquals(listOf(CRITICAL to 1, WARNING to 5), counts.toList())
    }

    @Test
    fun `old counts next to current ones are a doubt, and only old ones are old`() {
        val old = item("a", CRITICAL to 1, problem = ReadProblem.UNREACHABLE)

        val mixed = dataOf(old, item("b", WARNING to 1)).overviewAt(NOW)
        assertEquals(old.profile, mixed.doubt?.run { alerts?.profile })
        assertEquals(false, mixed.isOld)

        assertEquals(true, dataOf(old, item("b")).overviewAt(NOW).isOld)
    }

    @Test
    fun `the worst alert can be in each profile, and a silenced one does not count`() {
        val slow = SAMPLE_WATCH_ALERT.copy(name = "Slow", severity = WARNING)
        val silenced = SAMPLE_WATCH_ALERT.copy(isSilenced = true)

        assertEquals("DiskFull", worstOf(listOf(slow), listOf(SAMPLE_WATCH_ALERT)))
        assertEquals("Slow", worstOf(listOf(slow), listOf(silenced)))
        assertNull(worstOf(listOf(silenced), null))
    }

    @Test
    fun `the time is the one of the oldest answer, and each profile becomes old at its own time`() {
        val before = NOW - Duration.ofMinutes(10)
        val data = dataOf(item("a"), item("b", readAt = before), item("c", readAt = before))

        assertEquals(before, data.overviewAt(NOW).readAt)
        assertEquals(listOf(before + HALF_AN_HOUR, NOW + HALF_AN_HOUR), data.changesAfter(NOW))
        assertEquals(listOf(NOW + HALF_AN_HOUR), data.changesAfter(before + HALF_AN_HOUR))
    }

    private fun PhoneData.order() = statesOf(NOW).map { it.alerts?.run { profile.value } }

    private fun worstOf(vararg alerts: List<WatchAlert>?): String? {
        val items =
            alerts.mapIndexed { index, list ->
                val content = WatchContent(emptyMap(), list?.let { WatchContent.Details(it, it.size) })
                item("$index").copy(reading = Reading(Dated(content, NOW)))
            }
        return dataOf(*items.toTypedArray()).overviewAt(NOW).worst?.run { name }
    }

    private fun dataOf(vararg items: WatchAlerts) =
        PhoneData.Alerts(items.mapIndexed { index, item -> item.copy(isActive = index == 0) })

    private fun item(
        id: String,
        vararg counts: Pair<AlertSeverity, Int>,
        readAt: Instant = NOW,
        problem: ReadProblem? = null,
    ) = SAMPLE_WATCH_ALERTS.copy(
        profile = ProfileId(id),
        reading = Reading(Dated(WatchContent(counts.toMap(), details = null), readAt), problem),
    )
}
