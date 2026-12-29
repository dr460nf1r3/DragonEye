package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WatchFollowerTest {
    private val bench = WatchBench().apply { server.alerts += alert() }

    @Test
    fun `a watch without data gets each profile at the start`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.follow(backgroundScope)
            assertEquals(setOf(HOME.id, WORK.id), bench.written())
        }

    @Test
    fun `the app lock removes the names at once and brings them back`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.follow(backgroundScope)
            bench.lock.setEnabled(true)
            assertFalse("DiskFull" in bench.outlet.textOf(HOME.id))
            assertFalse("Work" in bench.outlet.textOf(WORK.id))

            bench.lock.setEnabled(false)
            assertEquals(1, bench.details(HOME)?.run { alerts.size })
            assertEquals("Work", bench.item(WORK)?.name)
        }

    @Test
    fun `the app lock removes the whole item if nothing takes the one without names`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.follow(backgroundScope)
            bench.outlet.isFull = true

            bench.lock.setEnabled(true)

            assertEquals(emptySet<ProfileId>(), bench.written())
        }

    @Test
    fun `the app lock removes the names as soon as Google Play services work again`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.follow(backgroundScope)
            bench.outlet.isBroken = true
            bench.lock.setEnabled(true)
            advanceTimeBy(60_000)
            assertTrue("DiskFull" in bench.outlet.textOf(HOME.id))

            bench.outlet.isBroken = false
            advanceTimeBy(60_000)

            assertFalse("DiskFull" in bench.outlet.textOf(HOME.id))
            assertEquals(true, bench.item()?.isAppLocked)
        }

    /** The names come with the next answer of the server, and the lock is not the reason for that. */
    @Test
    fun `the item says at once that the app lock is off, also without the server`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.follow(backgroundScope)
            bench.lock.setEnabled(true)
            assertEquals(true, bench.item()?.isAppLocked)
            bench.server.error = StackError.Server(status = 502, message = "down")

            bench.lock.setEnabled(false)

            assertNull(bench.details())
            assertEquals(false, bench.item()?.isAppLocked)
        }

    /** The user must not wait for a server that does not answer. */
    @Test
    fun `the app lock removes the names also while a request runs`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.follow(backgroundScope)
            bench.whileReading = { CompletableDeferred<Unit>().await() }
            bench.profiles.save(WORK.copy(id = ProfileId("new")))

            bench.lock.setEnabled(true)

            assertFalse("DiskFull" in bench.outlet.textOf(HOME.id))
        }

    @Test
    fun `an answer that comes after the lock has no names`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.follow(backgroundScope)
            bench.whileReading = { bench.lock.setEnabled(true) }
            bench.server.alerts += named("Late", severity = "critical")

            bench.alerts.alerts(HOME)

            assertNull(bench.details(HOME))
        }

    @Test
    fun `the items follow the name, the active profile and a deletion`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.follow(backgroundScope)
            bench.profiles.save(HOME.copy(name = "Attic"))
            assertEquals("Attic", bench.item(HOME)?.name)

            bench.profiles.activate(WORK.id)
            assertEquals(listOf(false, true), listOf(HOME, WORK).map { bench.item(it)?.isActive })

            bench.profiles.delete(HOME.id)
            assertEquals(setOf(WORK.id), bench.written())
        }

    @Test
    fun `another Grafana gives its own alerts to the watch at once`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.follow(backgroundScope)
            bench.items.forget(HOME.id, ProfileEnd.MOVED)
            assertNull(bench.details(HOME))

            bench.profiles.save(HOME.copy(grafanaUrl = "https://other.example.org"))

            assertNotNull(bench.details(HOME))
        }

    @Test
    fun `an item of an older version is written again`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.outlet.put(HOME.id, """{"version":0}""".encodeToByteArray())
            bench.outlet.put(ProfileId("gone"), ByteArray(0))

            bench.follow(backgroundScope)

            assertNotNull(bench.item(HOME))
            assertEquals(setOf(HOME.id, WORK.id), bench.written())
        }

    /** The names of the last time stay on a watch that comes back. */
    @Test
    fun `without a watch it reads nothing but still removes the names`() =
        runTest(UnconfinedTestDispatcher()) {
            bench.alerts.alerts(HOME)
            bench.outlet.isPaired = false
            bench.lock.setEnabled(true)

            bench.follow(backgroundScope)

            assertNull(bench.details(HOME))
            assertEquals(setOf(HOME.id), bench.written())
        }
}
