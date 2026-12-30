package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStateRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStates
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent.AlertState
import org.dr460nf1r3.dragoneye.core.dashboard.model.MOST_EVENTS
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.data.prometheus.AlertServer.ServedRule
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private const val MINUTE = 60L
private const val HOUR = 60 * MINUTE

// 14:50 on a day whose midnight is a full step.
private const val NOW = 1_798_243_200L + 14 * HOUR + 50 * MINUTE
private val PANEL = PanelKey("1")

/** An alert that fires now is never missing and never shown as ended. */
class AlertNowTest {
    private val phone = MovedClock(Instant.ofEpochSecond(NOW))
    private val server = AlertServer { NOW }

    @Test
    fun `a slow group of rules does not make the times of a fast one coarse`() =
        runTest {
            val short = NOW - 90 * MINUTE + 30..NOW - 90 * MINUTE + 100
            serve("Fast", 15, short, NOW - 45 * MINUTE..NOW)
            serve("Slow", HOUR, 0..1L)

            val (ended, active) = read(2.hours)

            assertNear(expected = short.first, actual = ended.start.epochSecond, distance = 15)
            assertNear(expected = short.last, actual = ended.end.epochSecond, distance = 15)
            assertNear(expected = NOW - 45 * MINUTE, actual = active.start.epochSecond, distance = 15)
            assertEquals(listOf(false, true), listOf(ended.isActive, active.isActive))
        }

    @Test
    fun `a long range has a firing that is shorter than its step`() =
        runTest {
            val short = NOW - 20 * 24 * HOUR..NOW - 20 * 24 * HOUR + 10 * MINUTE
            serve("Fast", 15, short, NOW - 10 * MINUTE..NOW - 5 * MINUTE)

            val states = read(30.days)

            assertEquals(2, states.size)
            assertNear(expected = short.first, actual = states.first().start.epochSecond, distance = 2 * HOUR)
            assertEquals(
                "It ended, also if the last step is not over",
                listOf(false, false),
                states.map { it.isActive },
            )
        }

    @Test
    fun `an alert that fires now is active, whatever the range, the group and the age of the alert are`() =
        runTest {
            val ranges = listOf(5.minutes, 1.hours, 24.hours, 30.days)
            val intervals = listOf(15L, MINUTE, 5 * MINUTE, HOUR)
            val ages = listOf(20L, 7 * MINUTE, 2 * HOUR, 60 * 24 * HOUR)
            for (range in ranges) {
                for (interval in intervals) {
                    for (age in ages.filter { it > interval }) {
                        serve("Down", interval, NOW - age..NOW)
                        val states = read(range)
                        val case = "range $range, interval $interval, age $age: $states"
                        assertEquals(case, listOf(true), states.map { it.isActive })
                        assertEquals(case, NOW, states.single().end.epochSecond)
                    }
                }
            }
        }

    @Test
    fun `an alert that fires is also active with a wrong clock of the phone and with a range into the future`() =
        runTest {
            for (interval in listOf(15L, 5 * MINUTE, HOUR)) {
                serve("Down", interval, NOW - 3 * HOUR..NOW)
                for (error in listOf(-20L, -7L, -1L, 1L, 7L, 20L)) {
                    phone.now = Instant.ofEpochSecond(NOW + error * MINUTE)
                    val states = read(6.hours) + read(6.hours, after = 3.hours)
                    assertEquals("clock $error, interval $interval", listOf(true, true), states.map { it.isActive })
                    assertEquals(listOf(phone.now, phone.now), states.map { it.end })
                }
            }
        }

    @Test
    fun `an alert that ended is not active`() =
        runTest {
            for (interval in listOf(15L, 5 * MINUTE, HOUR)) {
                serve("Down", interval, NOW - 9 * HOUR..NOW - interval - 30)
                for (range in listOf(12.hours, 30.days)) {
                    val states = read(range)
                    assertEquals("range $range, interval $interval", listOf(false), states.map { it.isActive })
                }
            }
        }

    @Test
    fun `an alert that ended and fires again is two periods`() =
        runTest {
            serve("Down", 15, NOW - 40 * MINUTE..NOW - 30 * MINUTE, NOW - 1..NOW)
            assertEquals(listOf(false), read(1.hours).map { it.isActive })

            serve("Down", 15, NOW - 40 * MINUTE..NOW - 30 * MINUTE, NOW - 20..NOW)
            assertEquals(listOf(false, true), read(1.hours).map { it.isActive })
        }

    @Test
    fun `a range in the past knows what fired at its end`() =
        runTest {
            serve("Down", 15, NOW - 26 * HOUR..NOW - 24 * HOUR + 10)
            val end = NOW - 24 * HOUR - 20 * MINUTE

            phone.now = Instant.ofEpochSecond(NOW)
            val states = read(1.hours, after = -(24.hours + 20.minutes))

            assertEquals(listOf(true to end), states.map { it.isActive to it.end.epochSecond })
        }

    @Test
    fun `a range that is only in the future has no alert`() =
        runTest {
            serve("Down", 15, NOW - HOUR..NOW)

            assertEquals(emptyList<AlertState>(), read(1.hours, after = 3.hours))
        }

    @Test
    fun `a firing in a long step begins after its waiting time`() =
        runTest {
            serve("Down", 15, NOW - 45 * MINUTE..NOW, wait = 5 * MINUTE)

            val firing = read(30.days).single { it.isFiring }

            assertNear(expected = NOW - 40 * MINUTE, actual = firing.start.epochSecond, distance = 15)
        }

    @Test
    fun `of too many states the active ones and then the newest ones stay`() =
        runTest {
            serve("Old", 15, NOW - 3 * HOUR..NOW)
            serve("Blinking", 15, *Array(2_000) { NOW - 100 - (it + 1) * MINUTE..NOW - 100 - it * MINUTE - 40 })

            val answer = answer(24.hours, resolution = 1.seconds)

            val states = answer.byPanel.getValue(PANEL)
            assertEquals(MOST_EVENTS to true, states.size to answer.isIncomplete)
            assertEquals(listOf("Old"), states.filter { it.isActive }.map { it.name })
            assertNear(
                expected = NOW - 1_000 * MINUTE,
                actual = states.first().start.epochSecond,
                distance = 3 * MINUTE,
            )
        }

    @Test
    fun `an alert that fires is there with its start, also if too many alerts are active`() =
        runTest {
            serveWaiting()
            serve("Down", 15, NOW - 45 * MINUTE..NOW)
            serve("Slow", HOUR, NOW - 3 * HOUR..NOW)

            val answer = answer(4.hours, resolution = 40.seconds)

            val firing = answer.byPanel.getValue(PANEL).filter { it.isFiring }
            assertEquals(mapOf("Down" to true, "Slow" to true), firing.associate { it.name to it.isActive })
            val down = firing.single { it.name == "Down" }
            assertNear(expected = NOW - 45 * MINUTE, actual = down.start.epochSecond, distance = 40)
            assertTrue("Others are missing", answer.isIncomplete)
        }

    @Test
    fun `an alert that ended does not fire, also if too many alerts wait`() =
        runTest {
            serveWaiting()
            serve("Down", 15, NOW - 45 * MINUTE..NOW - 20)

            val firing = read(1.hours).filter { it.isFiring }

            assertEquals(listOf("Down" to false), firing.map { it.name to it.isActive })
        }

    @Test
    fun `asks for more only if an answer is cut`() =
        runTest {
            serve("Down", 15, NOW - 45 * MINUTE..NOW)
            read(1.hours)
            assertEquals(3, server.queries.size)

            serveWaiting()
            server.queries.clear()
            read(1.hours)
            assertEquals(5, server.queries.size)
        }

    private fun serveWaiting() = repeat(600) { serve("Waiting$it", 15, NOW - 45 * MINUTE..NOW, wait = 24 * HOUR) }

    private fun serve(
        name: String,
        interval: Long,
        vararg active: LongRange,
        wait: Long = 0,
    ) {
        server.rules.removeAll { it.name == name }
        server.rules += ServedRule(name = name, interval = interval, active = active.toList(), wait = wait)
    }

    // A new source reads the rules again.
    private suspend fun read(
        length: Duration,
        after: Duration = Duration.ZERO,
    ): List<AlertState> = answer(length, (length / 360).coerceAtLeast(1.seconds), after).byPanel[PANEL].orEmpty()

    private suspend fun answer(
        length: Duration,
        resolution: Duration,
        after: Duration = Duration.ZERO,
    ): AlertStates {
        val end = phone.now.epochSecond + after.inWholeSeconds
        val start = Instant.ofEpochSecond(end - length.inWholeSeconds)
        val range = TimeRange(start = start, end = Instant.ofEpochSecond(end))
        val request = AlertStateRequest(mapOf(PANEL to listOf("up")), range, resolution)
        return ProxyAlertStates(
            http = server.http,
            threads = ParserThreads(),
            clock = phone,
            owners = FakeProfileOwners(),
        ).read(SAMPLE_PROFILE, request)
            .expectSuccess()
    }

    private fun assertNear(
        expected: Long,
        actual: Long,
        distance: Long,
    ) = assertTrue("$actual is not near $expected", actual in expected - distance..expected + distance)
}
