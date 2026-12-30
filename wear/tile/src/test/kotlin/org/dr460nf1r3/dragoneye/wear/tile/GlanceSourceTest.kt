package org.dr460nf1r3.dragoneye.wear.tile

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.testing.fakes.FakePhoneLink
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GlanceSourceTest {
    private val phone = FakePhoneLink()
    private val content = PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS))

    @Test
    fun `without any item the tile wakes the phone and shows what it writes`() =
        runTest {
            val glance = async { phone.glanceAt { READ_AT } }
            runCurrent()
            assertEquals(listOf(WatchRequest.Refresh()), phone.requests)

            phone.data.value = content
            assertEquals(content.toGlance(READ_AT), glance.await())
        }

    @Test
    fun `the system waits at most 2 seconds for a phone that writes nothing`() =
        runTest {
            assertEquals(glanceOf(WatchState.Missing), phone.glanceAt { READ_AT })
            assertEquals(2_000L, currentTime)
        }

    @Test
    fun `after a failed read the tile waits for the next one and does not ask the phone`() =
        runTest {
            phone.data.value = PhoneData.Unreadable
            val glance = async { phone.glanceAt { READ_AT } }
            runCurrent()

            phone.data.value = content
            assertEquals(content.toGlance(READ_AT), glance.await())
            assertTrue(phone.requests.isEmpty())
        }

    @Test
    fun `an item needs no phone`() =
        runTest {
            phone.data.value = content

            assertEquals(content.toGlance(READ_AT), phone.glanceAt { READ_AT })
            assertTrue(phone.requests.isEmpty())
        }
}
