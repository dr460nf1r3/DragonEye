package org.dr460nf1r3.dragoneye.wear.watch

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.wear.PHONE_CAPABILITY
import org.dr460nf1r3.dragoneye.core.wear.WatchPaths
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneEventsTest {
    private val alerts = WatchPaths.itemOf(SAMPLE_WATCH_ALERTS.profile) to SAMPLE_WATCH_ALERTS.toBytes()
    private val dataLayer = FakeWatchDataLayer().apply { stored.value = mapOf(alerts) }
    private val drawn = mutableListOf<String>()
    private val events =
        PhoneEvents(dataLayer, setOf(PhoneDataObserver { drawn += "tile" }, PhoneDataObserver { drawn += "count" }))

    @Test
    fun `each surface of the watch draws the new data`() {
        events.onData()

        assertEquals(listOf("tile", "count"), drawn)
    }

    @Test
    fun `the watch forgets the alerts when the user removes the app of the phone`() =
        runTest {
            dataLayer.isInstalled = false
            events.onCapability(PHONE_CAPABILITY)

            assertEquals(emptyMap<Any, Any>(), dataLayer.stored.value)
        }

    @Test
    fun `the watch keeps the alerts of a phone out of reach`() =
        runTest {
            dataLayer.isConnected = false
            events.onCapability(PHONE_CAPABILITY)

            assertEquals(mapOf(alerts), dataLayer.stored.value)
        }
}
