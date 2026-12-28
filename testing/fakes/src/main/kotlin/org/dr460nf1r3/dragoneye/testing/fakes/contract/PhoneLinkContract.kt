package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneLink
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the fake and the Data Layer must have in common. */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class PhoneLinkContract {
    protected abstract val link: PhoneLink

    /** The requests that the phone got. */
    protected abstract val received: List<WatchRequest>

    /** What the app of the phone opened. */
    protected abstract val opened: List<PhoneTarget>

    protected abstract fun setConnected(isConnected: Boolean)

    /** Makes it the only data of the phone. */
    protected abstract fun writeOnPhone(alerts: WatchAlerts)

    /** The next answer of the phone. The test can call it before or after the request. */
    protected abstract fun answerOnPhone(answer: WatchAnswer)

    @Test
    fun `the watch keeps the data of the phone, also without a connection`() =
        runTest {
            assertEquals(PhoneData.Missing, link.data.first())

            writeOnPhone(SAMPLE_WATCH_ALERTS)
            setConnected(false)

            assertEquals(PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS)), link.data.first())
        }

    @Test
    fun `new data arrives while the watch looks at it`() =
        runTest {
            val changed = async { link.data.first { it is PhoneData.Alerts } }
            runCurrent()

            writeOnPhone(SAMPLE_WATCH_ALERTS)

            assertEquals(PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS)), changed.await())
        }

    @Test
    fun `the phone gets a request one time, and the watch its answer`() =
        runTest {
            val reply = send()
            answerOnPhone(WatchAnswer.Refreshed())

            assertEquals(PhoneReply.Answered(WatchAnswer.Refreshed()), reply.await())
            assertEquals(listOf(REFRESH), received)
        }

    @Test
    fun `without a phone nothing is sent and nothing opens`() =
        runTest {
            setConnected(false)

            assertEquals(PhoneReply.NoPhone, link.send(REFRESH))
            assertFalse(link.open(TARGET))
            assertEquals(emptyList<Any>(), received + opened)
        }

    @Test
    fun `opens the alert on the phone`() =
        runTest {
            assertTrue(link.open(TARGET))
            assertEquals(listOf(TARGET), opened)
        }

    private fun TestScope.send() = async { link.send(REFRESH) }.also { runCurrent() }

    private companion object {
        val HOME = ProfileId("home")
        val REFRESH = WatchRequest.Refresh(HOME)
        val TARGET = PhoneTarget(HOME, alert = null)
    }
}
