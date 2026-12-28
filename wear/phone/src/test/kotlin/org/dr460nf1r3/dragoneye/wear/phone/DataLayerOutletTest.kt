package org.dr460nf1r3.dragoneye.wear.phone

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchOutlet
import org.dr460nf1r3.dragoneye.core.wear.WatchPaths
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.dr460nf1r3.dragoneye.testing.fakes.contract.WatchOutletContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataLayerOutletTest : WatchOutletContract() {
    private val dataLayer = FakePhoneDataLayer()
    private val path = WatchPaths.itemOf(SAMPLE_WATCH_ALERTS.profile)
    override val outlet: WatchOutlet = DataLayerOutlet(dataLayer)

    override fun setPaired(isPaired: Boolean) {
        dataLayer.watches = if (isPaired) setOf(WATCH) else emptySet()
    }

    override fun setBroken(isBroken: Boolean) {
        dataLayer.isBroken = isBroken
    }

    override fun putForeign(
        profile: ProfileId,
        bytes: ByteArray,
    ) {
        dataLayer.putFrom(node = PHONE, path = WatchPaths.itemOf(profile), content = bytes)
    }

    /** A watch can have two phones, and each phone sees the items of the other one. */
    @Test
    fun `an item of another node does not count and stays`() =
        runTest {
            dataLayer.putFrom(node = "other phone", path = path, content = SAMPLE_WATCH_ALERTS.toBytes())

            assertEquals(emptyMap<ProfileId, WatchAlerts?>(), outlet.items())
            outlet.delete(SAMPLE_WATCH_ALERTS.profile)

            assertTrue("other phone" to path in dataLayer.contents.value)
        }

    @Test
    fun `without Google Play services nobody knows if there is a watch`() =
        runTest {
            dataLayer.watches = null

            assertNull(outlet.hasWatch())
        }
}
