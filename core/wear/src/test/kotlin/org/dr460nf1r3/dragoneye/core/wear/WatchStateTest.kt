package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.testing.fakes.ALERT_OVER
import org.dr460nf1r3.dragoneye.testing.fakes.ALL_CLEAR
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.dr460nf1r3.dragoneye.testing.fakes.WATCH_CASES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

private val TARGET = PhoneTarget(SAMPLE_WATCH_ALERTS.profile, SAMPLE_WATCH_ALERT.fingerprint)

class WatchStateTest {
    private val states = WATCH_CASES.associateWith { it.data.stateOf(choice = null, it.now) }
    private val statesOfAlert =
        WATCH_CASES
            .filter { it.data.find(TARGET) == null }
            .associateWith { it.data.stateWithout(TARGET, choice = null, it.now) }

    @Test
    fun `only current data without an active alert is an all-clear`() {
        assertEquals(
            WATCH_CASES.filter { it.says == ALL_CLEAR },
            states.filterValues { it is WatchState.Empty }.keys.toList(),
        )
    }

    @Test
    fun `an alert is only over if the current and complete list of its profile does not have it`() {
        assertEquals(
            WATCH_CASES.filter { it.saysOfAlert == ALERT_OVER },
            statesOfAlert.filterValues { it is WatchState.Over }.keys.toList(),
        )
    }

    /** The surfaces read the same cases, so a new state is not without a test there. */
    @Test
    fun `the cases have each state`() {
        val tested = (states.values + statesOfAlert.values).map { it.javaClass }.toSet()

        assertEquals(leavesOf(WatchState::class.java), tested)
    }

    @Test
    fun `without the item of the active profile no other one takes its place`() {
        val work = SAMPLE_WATCH_ALERTS.copy(profile = WORK.id, name = "Work", isActive = false)
        val broken = "{".encodeToByteArray()

        val data = PhoneData.from(listOf(work.toBytes(), broken))

        assertEquals(WatchState.NotRead(alerts = null, problem = null), data.stateOf(choice = null, NOW))
        assertEquals(work, data.stateOf(choice = WORK.id, NOW).alerts)
    }

    @Test
    fun `a profile is only the single one if the watch has all items`() {
        val item = SAMPLE_WATCH_ALERTS.toBytes()

        assertTrue((PhoneData.from(listOf(item)) as PhoneData.Alerts).isOnlyProfile)
        val unsure = PhoneData.from(listOf(item, "{".encodeToByteArray())) as PhoneData.Alerts
        assertFalse(unsure.isOnlyProfile)
        val inactive = SAMPLE_WATCH_ALERTS.copy(isActive = false)
        assertFalse("the active one is missing", PhoneData.Alerts(listOf(inactive)).isOnlyProfile)
    }

    @Test
    fun `an open alert stays while its profile has it, whatever the watch shows`() {
        val work = SAMPLE_WATCH_ALERTS.copy(profile = WORK.id)
        val data = PhoneData.Alerts(listOf(work, SAMPLE_WATCH_ALERTS.copy(isActive = false)))

        assertEquals(SAMPLE_WATCH_ALERT, data.find(TARGET))
        assertNull(data.find(PhoneTarget(SAMPLE_WATCH_ALERTS.profile, alert = null)))
        assertNull(PhoneData.Missing.find(TARGET))
    }

    @Test
    fun `current data ends by itself`() {
        val data = PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS))
        val end = NOW + Duration.ofMinutes(30)

        val states = listOf(end.minusMillis(1), end).map { data.stateOf(choice = null, it) }

        assertEquals(end, SAMPLE_WATCH_ALERTS.currentUntil)
        assertEquals(listOf(false, true), states.map { it is WatchState.Old })
    }

    private fun leavesOf(type: Class<*>): Set<Class<*>> =
        type.permittedSubclasses?.flatMapTo(mutableSetOf()) { leavesOf(it) } ?: setOf(type)
}
