package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchOutlet
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The rules for the items, which the fake and the Data Layer both follow. */
abstract class WatchOutletContract {
    protected abstract val outlet: WatchOutlet

    protected abstract fun setPaired(isPaired: Boolean)

    /** Makes each call fail, or work again, as missing Google Play services do. */
    protected abstract fun setBroken(isBroken: Boolean)

    /** Writes bytes that this version of the app did not write. */
    protected abstract fun putForeign(
        profile: ProfileId,
        bytes: ByteArray,
    )

    @Test
    fun `each profile has one item, and the last write counts`() =
        runTest {
            assertEquals(emptyMap<ProfileId, WatchAlerts?>(), outlet.items())

            assertTrue(outlet.write(HOME))
            assertTrue(outlet.write(WORK))
            assertTrue(outlet.write(HOME.copy(isActive = false)))

            val expected = mapOf(HOME.profile to HOME.copy(isActive = false), WORK.profile to WORK)
            assertEquals(expected, outlet.items())
        }

    @Test
    fun `a deleted item is gone, and to delete it again is no error`() =
        runTest {
            outlet.write(HOME)
            outlet.write(WORK)

            repeat(2) { assertTrue(outlet.delete(HOME.profile)) }

            assertEquals(mapOf(WORK.profile to WORK), outlet.items())
        }

    @Test
    fun `a change that fails is an answer and keeps the old item`() =
        runTest {
            outlet.write(HOME)
            setBroken(true)

            assertFalse(outlet.write(HOME.copy(isActive = false)))
            assertFalse(outlet.delete(HOME.profile))

            setBroken(false)
            assertEquals(mapOf(HOME.profile to HOME), outlet.items())
        }

    /** The phone would take it for a watch without data and write over the last alerts. */
    @Test
    fun `items that nobody can read are not missing`() =
        runTest {
            outlet.write(HOME)
            setBroken(true)

            assertNull(outlet.items())
        }

    /** The phone must find it, or it stays on the watch for ever. */
    @Test
    fun `an item of another version is there without content`() =
        runTest {
            putForeign(HOME.profile, "{}".encodeToByteArray())

            assertEquals(mapOf(HOME.profile to null), outlet.items())
        }

    @Test
    fun `knows if a watch has the app`() =
        runTest {
            setPaired(true)
            assertEquals(true, outlet.hasWatch())

            setPaired(false)
            assertEquals(false, outlet.hasWatch())
        }

    private companion object {
        val HOME = SAMPLE_WATCH_ALERTS
        val WORK = HOME.copy(profile = ProfileId("work"), name = "Work", isActive = false)
    }
}
