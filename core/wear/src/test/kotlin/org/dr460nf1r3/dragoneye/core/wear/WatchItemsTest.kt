package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val SIGNED_OUT = Reading<WatchContent>(last = null, problem = ReadProblem.SIGNED_OUT)

/** The content of an item must not outlive its user. */
@OptIn(ExperimentalCoroutinesApi::class)
class WatchItemsTest {
    private val bench = WatchBench().apply { server.alerts += alert() }

    @Test
    fun `a sign-out removes the content of its profile and says why`() =
        runTest {
            fill()

            bench.items.forget(HOME.id, ProfileEnd.SIGNED_OUT)

            assertEquals(SIGNED_OUT, bench.item()?.reading)
            assertFalse("DiskFull" in bench.outlet.textOf(HOME.id))
            assertNotNull(bench.details(WORK))
        }

    /** A watch that is away gets the items again when it comes back. */
    @Test
    fun `the content also goes without a watch`() =
        runTest {
            fill()
            bench.outlet.isPaired = false

            bench.items.forget(HOME.id, ProfileEnd.SIGNED_OUT)

            assertEquals(SIGNED_OUT, bench.item()?.reading)
        }

    @Test
    fun `a late answer after a sign-out does not write the content again`() =
        runTest {
            fill()
            bench.whileReading = {
                bench.logins.signedOut += HOME.id
                bench.items.forget(HOME.id, ProfileEnd.SIGNED_OUT)
            }

            bench.alerts.alerts(HOME)

            assertEquals(SIGNED_OUT, bench.item()?.reading)
        }

    @Test
    fun `another Grafana removes the content, and a late answer of the old one does not bring it back`() =
        runTest {
            fill()
            bench.whileReading = {
                bench.profiles.save(HOME.copy(grafanaUrl = "https://other.example.org"))
                bench.items.forget(HOME.id, ProfileEnd.MOVED)
            }

            bench.alerts.alerts(HOME)

            assertEquals(Reading<WatchContent>(), bench.item()?.reading)
        }

    @Test
    fun `a session that ends by itself removes the content, with a watch and without one`() =
        runTest {
            fill()
            bench.server.error = StackError.SignedOut
            bench.alerts.alerts(HOME)
            assertEquals(SIGNED_OUT, bench.item()?.reading)

            bench.outlet.isPaired = false
            bench.alerts.alerts(WORK)
            assertEquals(SIGNED_OUT, bench.item(WORK)?.reading)
        }

    @Test
    fun `a profile without an item gets none, and an item of another version goes away`() =
        runTest {
            bench.items.forget(HOME.id, ProfileEnd.SIGNED_OUT)
            assertNull(bench.item())

            bench.outlet.put(HOME.id, "{}".encodeToByteArray())
            bench.items.forget(HOME.id, ProfileEnd.SIGNED_OUT)

            assertTrue(bench.written().isEmpty())
        }

    @Test
    fun `a sign-out does not need to read the item that it removes`() =
        runTest {
            fill()
            bench.outlet.isUnreadable = true

            bench.items.forget(HOME.id, ProfileEnd.SIGNED_OUT)

            bench.outlet.isUnreadable = false
            assertEquals(setOf(WORK.id), bench.written())
        }

    /** The server does not need to answer for it. */
    @Test
    fun `the next start does what a sign-out could not do`() =
        runTest(UnconfinedTestDispatcher()) {
            fill()
            bench.logins.signedOut += HOME.id
            bench.outlet.isBroken = true
            bench.items.forget(HOME.id, ProfileEnd.SIGNED_OUT)
            bench.outlet.isBroken = false
            assertNotNull(bench.details())
            bench.whileReading = { CompletableDeferred<Unit>().await() }

            bench.follow(backgroundScope)

            assertEquals(SIGNED_OUT, bench.item()?.reading)
            assertNotNull(bench.details(WORK))
        }

    /** Google Play services can update themselves at the moment of the sign-out. */
    @Test
    fun `the same process also does what a sign-out could not do`() =
        runTest(UnconfinedTestDispatcher()) {
            fill()
            bench.follow(backgroundScope)
            bench.outlet.isBroken = true
            bench.logins.signedOut += HOME.id
            bench.items.forget(HOME.id, ProfileEnd.SIGNED_OUT)

            bench.outlet.isBroken = false
            advanceTimeBy(60_000)

            assertEquals(SIGNED_OUT, bench.item()?.reading)
        }

    @Test
    fun `the alerts of another Grafana also go later`() =
        runTest(UnconfinedTestDispatcher()) {
            fill()
            bench.follow(backgroundScope)
            bench.server.error = StackError.Unreachable
            forgetWithoutServices()

            assertGoneLater()
        }

    /** The settings have the new Grafana then, so only the debt knows that the item has the alerts of the old one. */
    @Test
    fun `the alerts of another Grafana also go after a new start`() =
        runTest(UnconfinedTestDispatcher()) {
            fill()
            forgetWithoutServices()
            bench.server.error = StackError.Unreachable

            bench.restart()
            bench.follow(backgroundScope)

            assertNull(bench.details())
            assertNotNull(bench.details(WORK))
        }

    @Test
    fun `a debt that is paid does not come back with a new start`() =
        runTest(UnconfinedTestDispatcher()) {
            fill()
            forgetWithoutServices()
            bench.alerts.alerts(HOME)
            assertNotNull(bench.details())
            bench.server.error = StackError.Unreachable

            bench.restart()
            bench.follow(backgroundScope)

            assertNotNull(bench.details())
        }

    @Test
    fun `without a file the process itself still knows the debt`() =
        runTest(UnconfinedTestDispatcher()) {
            fill()
            bench.follow(backgroundScope)
            bench.debts.isBroken = true
            bench.server.error = StackError.Unreachable
            forgetWithoutServices()

            assertGoneLater()
        }

    private suspend fun forgetWithoutServices() {
        bench.outlet.isBroken = true
        bench.items.forget(HOME.id, ProfileEnd.MOVED)
        bench.outlet.isBroken = false
        assertNotNull("the old content", bench.details())
    }

    private suspend fun assertGoneLater() {
        delay(60_000)
        assertNull(bench.details())
    }

    @Test
    fun `a session whose end nobody could write also ends later`() =
        runTest(UnconfinedTestDispatcher()) {
            fill()
            bench.follow(backgroundScope)
            bench.outlet.isBroken = true
            bench.server.error = StackError.SignedOut
            bench.alerts.alerts(HOME)

            bench.outlet.isBroken = false
            advanceTimeBy(60_000)

            assertEquals(SIGNED_OUT, bench.item()?.reading)
        }

    /** One call that never ends would otherwise stop each sign-out until the end of the process. */
    @Test
    fun `a call that never ends does not stop the next sign-out`() =
        runTest {
            fill()
            bench.outlet.delay = CompletableDeferred()
            bench.lock.setEnabled(true)
            bench.follow(backgroundScope)
            runCurrent()
            bench.outlet.delay = null
            advanceTimeBy(1_500)

            bench.items.forget(HOME.id, ProfileEnd.SIGNED_OUT)

            assertEquals(SIGNED_OUT, bench.item()?.reading)
        }

    @Test
    fun `a start that cannot read the items removes what nobody may see`() =
        runTest(UnconfinedTestDispatcher()) {
            fill()
            bench.logins.signedOut += HOME.id
            bench.outlet.isUnreadable = true
            bench.whileReading = { CompletableDeferred<Unit>().await() }

            bench.follow(backgroundScope)
            bench.outlet.isUnreadable = false
            assertEquals(setOf(WORK.id), bench.written())

            bench.outlet.isUnreadable = true
            bench.lock.setEnabled(true)
            bench.outlet.isUnreadable = false
            assertEquals(emptySet<Any>(), bench.written())
        }

    @Test
    fun `a slow watch does not hold the sign-out for more than two seconds`() =
        runTest {
            fill()
            bench.outlet.delay = CompletableDeferred()

            bench.items.forget(HOME.id, ProfileEnd.SIGNED_OUT)

            assertEquals(2_000L, currentTime)
        }

    private suspend fun fill() = listOf(HOME, WORK).forEach { bench.alerts.alerts(it) }
}
