package org.dr460nf1r3.dragoneye.wear.app.alerts

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakePhoneLink
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.dr460nf1r3.dragoneye.wear.app.action.PhoneEnd
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Duration

private val READ_AT = SAMPLE_WATCH_ALERTS.reading.last!!.readAt
private val OTHER = SAMPLE_WATCH_ALERTS.copy(profile = ProfileId("work"), name = "Work", isActive = false)
private val HOME = SAMPLE_WATCH_ALERTS.profile

@OptIn(ExperimentalCoroutinesApi::class)
class AlertsViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val phone = FakePhoneLink()
    private val clock = FakeClock(READ_AT)
    private val viewModel by lazy { AlertsViewModel(phone, clock) }
    private val shown get() = viewModel.state.value as AlertsState.Shown

    @Test
    fun `says why there are no alerts`() =
        runTest {
            assertEquals(AlertsState.Loading, viewModel.state.value)

            assertEquals(AlertsState.Missing(), stateOf(PhoneData.Missing))
            assertEquals(AlertsState.UpdateWatch, stateOf(PhoneData.UpdateWatch))
            assertEquals(AlertsState.UpdatePhone, stateOf(PhoneData.UpdatePhone))
        }

    @Test
    fun `shows the active profile until the user chooses another one`() =
        runTest {
            assertEquals(SAMPLE_WATCH_ALERTS, stateOf(SAMPLE_WATCH_ALERTS, OTHER).alerts)

            viewModel.choose(OTHER.profile)
            runCurrent()
            assertEquals(OTHER, shown.alerts)

            assertEquals("the phone deleted it", SAMPLE_WATCH_ALERTS, stateOf(SAMPLE_WATCH_ALERTS).alerts)
        }

    @Test
    fun `the data becomes old while the user looks at it`() =
        runTest {
            assertTrue(stateOf(SAMPLE_WATCH_ALERTS).isCurrent)

            clock.pass(Duration.ofMinutes(31))
            advanceTimeBy(61_000)

            assertFalse(shown.isCurrent)
        }

    @Test
    fun `the data is old at once when the user looks again after a long time`() =
        runTest {
            stateOf(SAMPLE_WATCH_ALERTS)
            clock.pass(Duration.ofMinutes(31))
            viewModel.refreshOld()
            runCurrent()

            assertFalse(shown.isCurrent)
        }

    @Test
    fun `finds an alert in old data, but not after the phone removed the content`() =
        runTest {
            val offline = SAMPLE_WATCH_ALERTS.withProblem(ReadProblem.UNREACHABLE)
            assertEquals(SAMPLE_WATCH_ALERT, stateOf(offline).find(SAMPLE_WATCH_ALERT.fingerprint))

            val signedOut = SAMPLE_WATCH_ALERTS.copy(reading = Reading(problem = ReadProblem.SIGNED_OUT))
            assertNull(stateOf(signedOut).find(SAMPLE_WATCH_ALERT.fingerprint))
        }

    @Test
    fun `asks the phone one time for the shown profile`() =
        runTest {
            stateOf(SAMPLE_WATCH_ALERTS, OTHER)
            viewModel.choose(OTHER.profile)
            runCurrent()
            viewModel.refresh()
            viewModel.refresh()
            runCurrent()

            assertEquals(listOf(WatchRequest.Refresh(OTHER.profile)), phone.requests)
            assertTrue(shown.isRefreshing)

            reply(PhoneReply.Answered(WatchAnswer.Refreshed))
            assertFalse(shown.isRefreshing)
            assertNull(shown.problem)
        }

    @Test
    fun `a failed refresh keeps the alerts and its reason until the next one`() =
        runTest {
            stateOf(SAMPLE_WATCH_ALERTS)
            viewModel.refresh()
            reply(PhoneReply.NoPhone)
            assertEquals(SAMPLE_WATCH_ALERTS to PhoneEnd.NO_PHONE, shown.alerts to shown.problem)

            viewModel.refresh()
            runCurrent()
            assertNull(shown.problem)
        }

    @Test
    fun `new data of the phone makes an old reason wrong`() =
        runTest {
            stateOf(SAMPLE_WATCH_ALERTS)
            viewModel.refresh()
            reply(PhoneReply.NoAnswer)
            assertEquals("a refresh changes nothing", PhoneEnd.NOT_REFRESHED, shown.problem)

            assertNull(stateOf(OTHER.copy(profile = HOME)).problem)
        }

    @Test
    fun `opening the app asks for new data only if the shown data is not from this minute`() =
        runTest {
            stateOf(SAMPLE_WATCH_ALERTS)
            viewModel.refreshOld()
            runCurrent()
            assertEquals(emptyList<Any>(), phone.requests)

            clock.pass(Duration.ofSeconds(61))
            viewModel.refreshOld()
            runCurrent()
            assertEquals(listOf(WatchRequest.Refresh(HOME)), phone.requests)
        }

    @Test
    fun `opening the app asks again after a failure of the phone`() =
        runTest {
            stateOf(SAMPLE_WATCH_ALERTS.withProblem(ReadProblem.UNREACHABLE))
            viewModel.refreshOld()
            runCurrent()

            assertEquals(listOf(WatchRequest.Refresh(HOME)), phone.requests)
        }

    @Test
    fun `opening the app without any item wakes the phone and shows how that ends`() =
        runTest {
            stateOf(PhoneData.Missing)
            viewModel.refreshOld()
            runCurrent()

            assertEquals(listOf(WatchRequest.Refresh()), phone.requests)
            assertEquals(AlertsState.Missing(isRefreshing = true), viewModel.state.value)

            reply(PhoneReply.NoPhone)
            assertEquals(AlertsState.Missing(problem = PhoneEnd.NO_PHONE), viewModel.state.value)
        }

    @Test
    fun `an emptied item says why it is empty`() =
        runTest {
            val signedOut = SAMPLE_WATCH_ALERTS.copy(reading = Reading(problem = ReadProblem.SIGNED_OUT))
            val moved = SAMPLE_WATCH_ALERTS.copy(reading = Reading())

            assertEquals(PhoneEnd.SIGNED_OUT, stateOf(signedOut).trouble)
            assertNull(stateOf(moved).trouble)
            assertNull(shown.content)
        }

    private fun TestScope.stateOf(data: PhoneData): AlertsState {
        viewModel.state.launchIn(backgroundScope)
        phone.data.value = data
        runCurrent()
        return viewModel.state.value
    }

    private fun TestScope.stateOf(vararg alerts: WatchAlerts) =
        stateOf(PhoneData.Alerts(alerts.toList())) as AlertsState.Shown

    private fun WatchAlerts.withProblem(problem: ReadProblem) = copy(reading = reading.copy(problem = problem))

    private fun TestScope.reply(reply: PhoneReply) {
        runCurrent()
        phone.answerTo(phone.requests.lastIndex).complete(reply)
        runCurrent()
    }
}
