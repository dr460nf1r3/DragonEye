package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.feedConditions
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val NOW: Instant = Instant.parse("2026-12-28T12:00:00Z")
private val OLD = Dated("old", NOW.minusSeconds(7_200))
private val NEW = Dated("new", NOW)

@OptIn(ExperimentalCoroutinesApi::class)
class KeptFeedTest {
    private val network = FakeDeviceNetwork()
    private var kept: Dated<String>? = OLD
    private var answer: suspend (Profile) -> Outcome<String> = { Outcome.Success("new") }
    private var reads = 0
    private val attempt =
        KeptAttempt(Clock.fixed(NOW, ZoneOffset.UTC), kept = { kept }) { profile ->
            reads++
            answer(profile)
        }
    private val feed = KeptFeed(feedConditions(Clock.fixed(NOW, ZoneOffset.UTC), network), attempt)

    @Test
    fun `gives the kept value while the server does not answer, and then the answer`() =
        runTest {
            val server = CompletableDeferred<Outcome<String>>()
            answer = { server.await() }
            val readings = readings()
            assertEquals(listOf(FeedReading(isLoading = true), FeedReading(OLD, isLoading = true)), readings)

            server.complete(Outcome.Success("new"))
            runCurrent()
            assertEquals(FeedReading(NEW), readings.last())
        }

    @Test
    fun `a failure keeps the value and its time`() =
        runTest {
            answer = { Outcome.Failure(StackError.UntrustedCertificate) }

            assertEquals(FeedReading(OLD, StackError.UntrustedCertificate), readings().last())
        }

    @Test
    fun `an error about the user or the right hides the value, also in the next attempt`() =
        runTest {
            listOf(StackError.SignedOut, StackError.Forbidden(null), StackError.NotFound).forEach { error ->
                answer = { Outcome.Success("new") }
                assertEquals(FeedReading(NEW), readings().last())
                answer = { Outcome.Failure(error) }
                assertEquals(FeedReading<String>(problem = error), readings().last())
                answer = { Outcome.Failure(StackError.Server(500, null)) }
                assertEquals(FeedReading<String>(problem = StackError.Server(500, null)), readings().last())
            }
        }

    /** A list that reads by itself would otherwise change between the error and the loading all the time. */
    @Test
    fun `an error without a value stays while the feed reads again by itself, and not after a request`() =
        runTest {
            val error = StackError.Forbidden(null)
            answer = { Outcome.Failure(error) }
            val readings = mutableListOf<FeedReading<String>>()
            val job = launch { feed.readings(SAMPLE_PROFILE, 30.seconds).collect(readings::add) }
            runCurrent()
            readings.clear()
            advanceTimeBy(31.seconds)
            job.cancel()
            assertEquals(listOf(true, false).map { FeedReading<String>(problem = error, isLoading = it) }, readings)

            assertEquals(FeedReading<String>(isLoading = true), readings().first())
        }

    @Test
    fun `a new collector starts with the value in memory`() =
        runTest {
            readings()
            kept = null

            assertEquals(listOf(FeedReading(NEW, isLoading = true), FeedReading(NEW)), readings())
        }

    @Test
    fun `the problem stays until the next attempt ends`() =
        runTest {
            answer = { Outcome.Failure(StackError.Unreachable) }
            readings()
            answer = { Outcome.Success("new") }

            val expected = listOf(FeedReading(OLD, StackError.Unreachable, isLoading = true), FeedReading(NEW))
            assertEquals(expected, readings())
        }

    @Test
    fun `another profile, or another address of it, never gets the value`() =
        runTest {
            readings()
            kept = null
            answer = { Outcome.Failure(StackError.Unreachable) }

            listOf(
                SAMPLE_PROFILE.copy(id = ProfileId("work")),
                SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org"),
            ).forEach { assertEquals(listOf(null, null), readings(it).map { reading -> reading.last }) }
        }

    @Test
    fun `reads again after the interval`() =
        runTest {
            readings(interval = 30.seconds)
            advanceTimeBy(29.seconds)
            assertEquals(1, reads)
            advanceTimeBy(2.seconds)
            assertEquals(2, reads)
        }

    @Test
    fun `another network starts one new attempt after an outage`() =
        runTest {
            answer = { Outcome.Failure(StackError.Unreachable) }
            readings()
            advanceTimeBy(300.seconds)
            assertEquals(1, reads)

            network.change(NetworkState.CONNECTED)
            advanceTimeBy(999.milliseconds)
            assertEquals(1, reads)
            advanceTimeBy(1.seconds)
            assertEquals(2, reads)
            advanceTimeBy(300.seconds)
            assertEquals(2, reads)
        }

    @Test
    fun `another network does not repeat a read that worked, or an error of the server`() =
        runTest {
            listOf(Outcome.Success("new"), Outcome.Failure(StackError.Server(500, null))).forEach { outcome ->
                answer = { outcome }
                reads = 0
                readings(interval = 30.seconds)
                network.change(NetworkState.CONNECTED)
                advanceTimeBy(10.seconds)
                assertEquals("$outcome", 1, reads)
            }
        }

    /** The change can come while the request waits for its timeout. */
    @Test
    fun `a network that changes during the request counts too`() =
        runTest {
            answer = {
                if (reads == 1) network.change(NetworkState.CONNECTED)
                Outcome.Failure(StackError.Unreachable)
            }
            readings()
            advanceTimeBy(2.seconds)

            assertEquals(2, reads)
        }

    private fun TestScope.readings(
        profile: Profile = SAMPLE_PROFILE,
        interval: Duration? = null,
    ): List<FeedReading<String>> {
        val seen = mutableListOf<FeedReading<String>>()
        backgroundScope.launch { feed.readings(profile, interval).collect(seen::add) }
        runCurrent()
        return seen
    }
}
