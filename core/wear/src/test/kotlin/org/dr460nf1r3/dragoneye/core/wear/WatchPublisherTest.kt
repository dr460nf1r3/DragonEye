package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

private val DOWN = StackError.Server(status = 500, message = "db-1 is down")

@OptIn(ExperimentalCoroutinesApi::class)
class WatchPublisherTest {
    private val bench = WatchBench()

    @Test
    fun `each answer that a part of the app reads goes to the watch`() =
        runTest {
            bench.server.alerts += alert()

            bench.alerts.alerts(HOME)
            bench.alerts.alerts(WORK)

            assertEquals(listOf("Home" to true, "Work" to false), names())
            assertEquals(listOf("DiskFull"), bench.details()?.run { alerts.map { it.name } })
            assertEquals(
                NOW,
                bench.item()?.run { reading.last?.readAt },
            )
        }

    @Test
    fun `with the app lock on, only the counts leave the phone`() =
        runTest {
            bench.lock.setEnabled(true)
            bench.server.alerts += alert(summary = "db-1 of ACME")

            bench.alerts.alerts(HOME)

            val content =
                bench.item()?.content
            assertEquals(WatchContent(mapOf(AlertSeverity.CRITICAL to 1), details = null), content)
            val text = bench.outlet.textOf(HOME.id)
            listOf("DiskFull", "ACME", "Home", DISK.value).forEach { assertFalse(it, it in text) }
        }

    @Test
    fun `no credential and no address of the profile leaves the phone`() =
        runTest {
            bench.server.alerts += alert()

            bench.alerts.alerts(HOME)

            val text = bench.outlet.textOf(HOME.id)
            listOf("http", "example.org", "clientId", "alertmanager").forEach { assertFalse(it, it in text) }
        }

    @Test
    fun `a failure keeps the alerts and says why`() =
        runTest {
            bench.server.alerts += alert()
            bench.alerts.alerts(HOME)
            bench.server.error = DOWN

            bench.alerts.alerts(HOME)

            assertEquals(ReadProblem.FAILED, bench.item()?.run { reading.problem })
            assertEquals(
                NOW,
                bench.item()?.run { reading.last?.readAt },
            )
            assertEquals(1, bench.details()?.run { alerts.size })
        }

    @Test
    fun `a failure does not replace alerts that the phone cannot read`() =
        runTest {
            bench.server.alerts += alert()
            bench.alerts.alerts(HOME)
            bench.outlet.isUnreadable = true
            bench.server.error = DOWN
            bench.alerts.alerts(HOME)
            bench.outlet.isUnreadable = false
            assertEquals(1, bench.details()?.run { alerts.size })

            bench.outlet.isUnreadable = true
            bench.server.error = null
            bench.server.alerts.clear()
            bench.alerts.alerts(HOME)
            bench.outlet.isUnreadable = false
            assertEquals("new alerts need no old ones", 0, bench.details()?.run { alerts.size })
        }

    @Test
    fun `a refusal removes the alerts, also ones that the phone cannot read`() =
        runTest {
            val refused = StackError.Forbidden("no permission")
            listOf(false, true).forEach { isUnreadable ->
                bench.server.error = null
                bench.server.alerts += alert()
                bench.alerts.alerts(HOME)
                bench.outlet.isUnreadable = isUnreadable
                bench.server.error = refused

                bench.alerts.alerts(HOME)

                bench.outlet.isUnreadable = false
                assertEquals(Reading<WatchContent>(problem = ReadProblem.FAILED), bench.item()?.reading)
            }
        }

    @Test
    fun `the same alerts again are only worth an item after ten minutes`() =
        runTest {
            bench.alerts.alerts(HOME)
            bench.pass(Duration.ofMinutes(10))
            bench.alerts.alerts(HOME)
            assertEquals(1, bench.outlet.writes)

            bench.pass(Duration.ofSeconds(1))
            bench.alerts.alerts(HOME)
            assertEquals(2, bench.outlet.writes)

            bench.server.alerts += alert()
            bench.alerts.alerts(HOME)
            assertEquals(3, bench.outlet.writes)
        }

    @Test
    fun `without a watch nothing is written`() =
        runTest {
            bench.outlet.isPaired = false

            bench.alerts.alerts(HOME)

            assertEquals(0, bench.outlet.writes)
        }

    @Test
    fun `a slow watch does not hold the alert list for more than two seconds`() =
        runTest {
            bench.outlet.delay = CompletableDeferred()

            bench.alerts.alerts(HOME)
            assertEquals(2_000L, currentTime)

            bench.outlet.delay = null
            bench.alerts.alerts(HOME)
            assertTrue(bench.item() != null)
        }

    @Test
    fun `an answer that nothing took goes to the watch later, also without a new event`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.follow(backgroundScope)
            assertEquals(emptyList<Any>(), bench.details()?.alerts)
            bench.server.alerts += alert()

            bench.outlet.isFull = true
            bench.alerts.alerts(HOME)
            assertEquals(emptyList<Any>(), bench.details()?.alerts)
            bench.outlet.isFull = false
            advanceTimeBy(60_000)

            assertEquals(1, bench.details()?.run { alerts.size })
        }

    /** The item is current and complete for the next process, so only the debt says that it is wrong. */
    @Test
    fun `an answer that nothing took goes to the watch after a new start`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.alerts.alerts(HOME)
            bench.server.alerts += alert()
            bench.outlet.isFull = true
            bench.alerts.alerts(HOME)
            bench.outlet.isFull = false

            bench.restart()
            bench.follow(backgroundScope)
            advanceTimeBy(60_000)

            assertEquals(1, bench.details()?.run { alerts.size })
        }

    @Test
    fun `an answer that the watch got later is not read again after each new start`() =
        runTest(UnconfinedTestDispatcher()) {
            listOf(HOME, WORK).forEach { bench.alerts.alerts(it) }
            bench.server.alerts += alert()
            bench.outlet.isFull = true
            bench.alerts.alerts(HOME)
            bench.outlet.isFull = false
            bench.alerts.alerts(HOME)

            bench.restart()
            var reads = 0
            bench.whileReading = { reads++ }
            bench.follow(backgroundScope)
            advanceTimeBy(60_000)

            assertEquals(0, reads)
        }

    @Test
    fun `a deleted profile leaves no debt`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.outlet.isSilent = true
            bench.alerts.alerts(HOME)
            bench.outlet.isSilent = false
            assertEquals(setOf(HOME.id), bench.debts.read().updates)
            bench.profiles.delete(HOME.id)

            bench.follow(backgroundScope)
            advanceTimeBy(60_000)

            assertEquals(Debts(), bench.debts.read())
        }

    @Test
    fun `an answer for which the watch was too slow goes to the watch later`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.follow(backgroundScope)
            bench.server.alerts += alert()

            bench.outlet.delay = CompletableDeferred()
            bench.alerts.alerts(HOME)
            bench.outlet.delay = null
            delay(60_000)

            assertEquals(1, bench.details()?.run { alerts.size })
        }

    /** The answer of the server is lost if the phone takes the silence for a phone without a watch. */
    @Test
    fun `an answer while Google Play services say nothing goes to the watch later`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.follow(backgroundScope)
            bench.server.alerts += alert()

            bench.outlet.isSilent = true
            bench.outlet.isBroken = true
            bench.alerts.alerts(HOME)
            bench.outlet.isSilent = false
            bench.outlet.isBroken = false
            advanceTimeBy(60_000)

            assertEquals(1, bench.details()?.run { alerts.size })
        }

    @Test
    fun `a failure while the phone cannot read its items goes to the watch later`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.follow(backgroundScope)
            bench.outlet.isUnreadable = true
            bench.server.error = DOWN
            bench.alerts.alerts(HOME)

            bench.outlet.isUnreadable = false
            advanceTimeBy(60_000)

            assertEquals(ReadProblem.FAILED, bench.item()?.run { reading.problem })
        }

    @Test
    fun `the phone does not read again and again for a write that worked`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.follow(backgroundScope)
            bench.outlet.isFull = true
            bench.server.alerts += alert()
            bench.alerts.alerts(HOME)
            bench.outlet.isFull = false
            advanceTimeBy(60_000)

            var reads = 0
            bench.whileReading = { reads++ }
            advanceTimeBy(3_600_000)

            assertEquals(0, reads)
        }

    @Test
    fun `an answer after the deletion of the profile does not bring it back`() =
        runTest {
            bench.whileReading = { bench.profiles.delete(HOME.id) }

            bench.alerts.alerts(HOME)

            assertNull(bench.item())
        }

    private suspend fun names() =
        bench.outlet
            .items()
            .orEmpty()
            .values
            .map { it?.name to it?.isActive }
}
