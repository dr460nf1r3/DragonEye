package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStateRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent.AlertState
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

private const val CYCLE = 120L
private const val EVALUATION = 5L
private const val WARM_UP = 4 * EVALUATION
private val PANEL = PanelKey("1")

/** The clock decides the times of the alert `Blinking` in `dev/stack/rules.yml`. */
class AlertStatesStackTest {
    private val clock = Clock.systemUTC()
    private val http = StackHttp(StackUser.VIEWER)
    private val source =
        ProxyAlertStates(http = http, threads = ParserThreads(), clock = clock, owners = FakeProfileOwners())

    @Test
    fun `an alert is pending from each even minute, fires 10 seconds later and ends after a minute`() =
        runTest(timeout = (3 * CYCLE).seconds) {
            val started = startOfPrometheus()
            val isComplete = { state: AlertState -> state.isFiring && state.isInCycleAfter(started) }
            val states =
                eventually(
                    read = { read("""up{job="prometheus"}""") },
                    limit = Duration.ofSeconds(2 * CYCLE),
                ) { states -> states.any(isComplete) }

            val firing = states.last(isComplete)
            val pending = states.last { !it.isFiring && it.cycle() == firing.cycle() }
            assertEquals(setOf("Blinking"), states.map { it.name }.toSet())
            assertEquals("info", firing.severity)
            assertTrue("pending from ${pending.start}", pending.start.epochSecond % CYCLE in 0..EVALUATION)
            assertTrue("firing from ${firing.start}", firing.start.epochSecond % CYCLE in 10..10 + 3 * EVALUATION)
            assertTrue("firing to ${firing.lastSecond()}", firing.lastSecond() % CYCLE in 55..60 + EVALUATION)
        }

    @Test
    fun `the target that is always down fires until now`() =
        runTest {
            val states =
                eventually(read = { read("""up{instance="127.0.0.1:9199"}""") }) { states ->
                    states.any { it.isFiring && it.isActive }
                }

            assertEquals(setOf("TargetDown" to "critical"), states.map { it.name to it.severity }.toSet())
        }

    @Test
    fun `a long step and a range into the future do not hide an alert`() =
        runTest(timeout = (3 * CYCLE).seconds) {
            eventually(
                read = { read("""up{job="prometheus"}""", range = Duration.ofDays(30), resolution = 2.hours) },
                limit = Duration.ofSeconds(2 * CYCLE),
            ) { states -> states.any { it.name == "Blinking" && it.isFiring } }

            val down = """up{instance="127.0.0.1:9199"}"""
            val month = read(down, Duration.ofDays(30), 2.hours)
            val today =
                read(
                    expression = down,
                    range = Duration.ofMinutes(15),
                    resolution = 1.seconds,
                    future = Duration.ofHours(9),
                )

            listOf(month, today).forEach { states -> assertEquals(1, states.count { it.isFiring && it.isActive }) }
        }

    // The data stays when the stack stops, so a cycle can be cut at its start or at its end. Only one that this
    // Prometheus evaluated from the start until after the end counts. After its start, Prometheus has no sample of
    // `up` before the first scrape, and it writes no `ALERTS` in its first two evaluations.
    private fun AlertState.isInCycleAfter(started: Long): Boolean =
        cycle() >= started + WARM_UP && clock.instant().epochSecond >= cycle() + CYCLE / 2 + 3 * EVALUATION

    private fun AlertState.cycle(): Long = start.epochSecond / CYCLE * CYCLE

    private suspend fun startOfPrometheus(): Long {
        val sample =
            ProxyLabelQueries(http, ParserThreads()).result(
                profile = TestStack.profile,
                source = TestStack.profile.prometheusUid,
                expression = """process_start_time_seconds{job="prometheus"}""",
                at = clock.instant(),
            )
        val (_, seconds) = sample.expectSuccess().single().split(' ')
        return seconds.toDouble().toLong()
    }

    private fun AlertState.lastSecond() = end.epochSecond

    private suspend fun read(
        expression: String,
        range: Duration = Duration.ofMinutes(15),
        resolution: kotlin.time.Duration = 1.seconds,
        future: Duration = Duration.ZERO,
    ): List<AlertState> {
        val now = clock.instant()
        val request =
            AlertStateRequest(
                expressions = mapOf(PANEL to listOf(expression)),
                range = TimeRange(start = now - range, end = now + future),
                resolution = resolution,
            )
        return source
            .read(TestStack.profile, request)
            .expectSuccess()
            .byPanel[PANEL]
            .orEmpty()
    }
}
