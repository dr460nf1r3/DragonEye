package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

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
            bench.server.error = StackError.Server(status = 502, message = "db-1 is down")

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
            bench.server.error = StackError.Server(status = 502, message = "db-1 is down")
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
