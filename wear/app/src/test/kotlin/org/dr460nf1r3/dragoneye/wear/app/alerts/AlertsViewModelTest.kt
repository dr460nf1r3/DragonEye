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
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakePhoneLink
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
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
    fun `says nothing before the first read`() =
        runTest {
            assertEquals(AlertsState.Loading, viewModel.state.value)
            assertEquals(WatchState.Missing, stateOf(PhoneData.Missing).groups.single())
        }

    @Test
    fun `asks no phone that has another version`() =
        runTest {
            listOf(PhoneData.UpdateWatch, PhoneData.UpdatePhone).forEach { data ->
                stateOf(data)
                viewModel.refresh()
                runCurrent()
            }
            assertEquals(emptyList<Any>(), phone.requests)
        }

    @Test
    fun `after a failed read the watch asks the phone again`() =
        runTest {
            stateOf(PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS), isReadable = false))
            viewModel.refreshOld()
            runCurrent()

            assertEquals(listOf(WatchRequest.Refresh()), phone.requests)
        }

    @Test
    fun `the data becomes old while the user looks at it`() =
        runTest {
            assertTrue(stateOf(SAMPLE_WATCH_ALERTS).groups.single() is WatchState.Active)

            clock.pass(Duration.ofMinutes(31))
            advanceTimeBy(61_000)

            assertTrue(shown.groups.single() is WatchState.Old)
        }

    @Test
    fun `the data is old at once when the user looks again after a long time`() =
        runTest {
            stateOf(SAMPLE_WATCH_ALERTS)
            clock.pass(Duration.ofMinutes(31))
            viewModel.refreshOld()
            runCurrent()

            assertTrue(shown.groups.single() is WatchState.Old)
        }

    @Test
    fun `asks the phone one time for all profiles`() =
        runTest {
            stateOf(SAMPLE_WATCH_ALERTS, OTHER)
            viewModel.refresh()
            viewModel.refresh()
            runCurrent()

            assertEquals(listOf(WatchRequest.Refresh()), phone.requests)
            assertTrue(shown.isRefreshing)

            reply(PhoneReply.Answered(WatchAnswer.Refreshed()))
            assertFalse(shown.isRefreshing)
            assertNull(shown.problem)
        }

    @Test
    fun `a failed refresh keeps the alerts and its reason until the next one`() =
        runTest {
            stateOf(SAMPLE_WATCH_ALERTS)
            viewModel.refresh()
            reply(PhoneReply.NoPhone)
            assertEquals(SAMPLE_WATCH_ALERTS to PhoneEnd.NO_PHONE, shown.groups.single().alerts to shown.problem)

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
            assertEquals(listOf(WatchRequest.Refresh()), phone.requests)
        }

    @Test
    fun `opening the app asks for new data if only one of the profiles is old`() =
        runTest {
            clock.pass(Duration.ofSeconds(61))
            val last = SAMPLE_WATCH_ALERTS.reading.last!!
            val new = Reading(last.copy(readAt = clock.instant()))
            stateOf(SAMPLE_WATCH_ALERTS.copy(reading = new), OTHER.copy(reading = new))
            viewModel.refreshOld()
            runCurrent()
            assertEquals(emptyList<Any>(), phone.requests)

            stateOf(SAMPLE_WATCH_ALERTS.copy(reading = new), OTHER)
            viewModel.refreshOld()
            runCurrent()
            assertEquals(listOf(WatchRequest.Refresh()), phone.requests)
        }

    @Test
    fun `the failure of one of several profiles is not the one of the list`() =
        runTest {
            val end = PhoneReply.Answered(WatchAnswer.Failed(ReadProblem.SIGNED_OUT))
            stateOf(SAMPLE_WATCH_ALERTS, OTHER)
            viewModel.refresh()
            reply(end)
            assertNull(shown.problem)
            assertFalse(shown.isRefreshing)

            stateOf(SAMPLE_WATCH_ALERTS)
            viewModel.refresh()
            reply(end)
            assertEquals("the only profile", PhoneEnd.SIGNED_OUT, shown.problem)
        }

    @Test
    fun `a failure of the link is the one of the list, also with several profiles`() =
        runTest {
            stateOf(SAMPLE_WATCH_ALERTS, OTHER)
            listOf(
                PhoneReply.NoPhone to PhoneEnd.NO_PHONE,
                PhoneReply.NoAnswer to PhoneEnd.NOT_REFRESHED,
                PhoneReply.UpdatePhone to PhoneEnd.UPDATE_PHONE,
                PhoneReply.Answered(WatchAnswer.NotWritten) to PhoneEnd.NOT_WRITTEN,
            ).forEach { (reply, end) ->
                viewModel.refresh()
                reply(reply)
                assertEquals(end, shown.problem)
            }
        }

    @Test
    fun `opening the app asks again after a failure of the phone`() =
        runTest {
            stateOf(SAMPLE_WATCH_ALERTS.withProblem(ReadProblem.UNREACHABLE))
            viewModel.refreshOld()
            runCurrent()

            assertEquals(listOf(WatchRequest.Refresh()), phone.requests)
        }

    @Test
    fun `opening the app without any item wakes the phone and shows how that ends`() =
        runTest {
            stateOf(PhoneData.Missing)
            viewModel.refreshOld()
            runCurrent()

            assertEquals(listOf(WatchRequest.Refresh()), phone.requests)
            assertTrue(shown.isRefreshing)

            reply(PhoneReply.NoPhone)
            assertEquals(WatchState.Missing to PhoneEnd.NO_PHONE, shown.groups.single() to shown.problem)
        }

    private fun TestScope.stateOf(data: PhoneData): AlertsState.Shown {
        viewModel.state.launchIn(backgroundScope)
        phone.data.value = data
        runCurrent()
        return shown
    }

    private fun TestScope.stateOf(vararg alerts: WatchAlerts) = stateOf(PhoneData.Alerts(alerts.toList()))

    private fun WatchAlerts.withProblem(problem: ReadProblem) = copy(reading = reading.copy(problem = problem))

    private fun TestScope.reply(reply: PhoneReply) {
        runCurrent()
        phone.answerTo(phone.requests.lastIndex).complete(reply)
        runCurrent()
    }
}
