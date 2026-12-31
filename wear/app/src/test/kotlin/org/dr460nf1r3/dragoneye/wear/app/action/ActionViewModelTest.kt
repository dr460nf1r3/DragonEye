package org.dr460nf1r3.dragoneye.wear.app.action

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.wear.ENDS_WITHIN
import org.dr460nf1r3.dragoneye.core.wear.NoNeed
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.Refusal
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer
import org.dr460nf1r3.dragoneye.core.wear.WatchLock
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakePhoneLink
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

private val TARGET = PhoneTarget(SAMPLE_WATCH_ALERTS.profile, SAMPLE_WATCH_ALERT.fingerprint)
private val READ_AT = SAMPLE_WATCH_ALERTS.reading.last!!.readAt
private val SENT_AT = READ_AT.plusSeconds(90)

@OptIn(ExperimentalCoroutinesApi::class)
class ActionViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val phone = FakePhoneLink().apply { data.value = PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS)) }
    private var lock = WatchLock.UNLOCKED
    private val viewModel = ActionViewModel(phone, { lock }, FakeClock(SENT_AT))

    @Test
    fun `sends the alert with the state of the screen lock and waits for the phone`() =
        runTest {
            lock = WatchLock.NOT_SET_UP
            viewModel.act(TARGET, NotificationAction.SILENCE_ONE_HOUR)
            runCurrent()

            val request = phone.requests.single() as WatchRequest.Act
            assertEquals(TARGET, PhoneTarget(request.profile, request.alert))
            assertEquals(NotificationAction.SILENCE_ONE_HOUR to WatchLock.NOT_SET_UP, request.action to request.lock)
            assertEquals("the phone refuses an old message", SENT_AT, request.sentAt)
            assertEquals(ActionState.Sending, viewModel.state.value)
        }

    @Test
    fun `a second tap sends nothing, and each action has its own name`() =
        runTest {
            viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
            runCurrent()
            viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
            runCurrent()
            assertEquals(1, phone.requests.size)

            reply(WatchAnswer.NothingToDo(NoNeed.SILENCED))
            viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
            runCurrent()
            val (first, second) = phone.requests.map { (it as WatchRequest.Act).id }
            assertNotEquals(first, second)
        }

    @Test
    fun `offers the undo for 10 seconds after the answer`() =
        runTest {
            viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
            advanceTimeBy(20_000)
            reply(WatchAnswer.Silenced)
            assertEquals(ActionState.Done(NotificationAction.ACKNOWLEDGE, secondsLeft = 10), viewModel.state.value)

            advanceTimeBy(9_500)
            assertEquals(ActionState.Done(NotificationAction.ACKNOWLEDGE, secondsLeft = 1), viewModel.state.value)

            advanceTimeBy(1_000)
            assertNull(viewModel.state.value)
        }

    @Test
    fun `takes back the action that the phone knows`() =
        runTest {
            viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
            reply(WatchAnswer.Silenced)
            lock = WatchLock.LOCKED
            viewModel.undo()
            viewModel.undo()
            runCurrent()

            val (act, undo) = phone.requests
            assertEquals(WatchRequest.Undo((act as WatchRequest.Act).id, WatchLock.LOCKED), undo)
            assertEquals(ActionState.TakingBack, viewModel.state.value)
            advanceTimeBy(15_000)
            assertEquals("the end of the offer hides nothing", ActionState.TakingBack, viewModel.state.value)

            reply(WatchAnswer.TakenBack)
            assertEquals(ActionState.Ended(PhoneEnd.TAKEN_BACK, target = null), viewModel.state.value)
            advanceTimeBy(5_000)
            assertNull("the screen closes itself", viewModel.state.value)
        }

    @Test
    fun `a failure stays on the screen, and the phone helps only where it can`() =
        runTest {
            viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
            reply(WatchAnswer.Failed(ReadProblem.UNREACHABLE))
            advanceTimeBy(60_000)
            assertEquals(ActionState.Ended(PhoneEnd.UNREACHABLE, target = null), viewModel.state.value)

            viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
            reply(WatchAnswer.ConfirmOnPhone)
            assertEquals(ActionState.Ended(PhoneEnd.CONFIRM_ON_PHONE, TARGET), viewModel.state.value)
        }

    @Test
    fun `a lost answer blocks the actions of the alert until the action cannot run any more`() =
        runTest {
            listOf(PhoneReply.NoAnswer, PhoneReply.Answered(WatchAnswer.Unknown)).forEach { lost ->
                viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
                reply(lost)

                assertEquals(ActionState.Ended(lost.toEnd()!!, TARGET), viewModel.state.value)
                assertEquals(mapOf(TARGET to SENT_AT + ENDS_WITHIN), viewModel.unsure.value)
            }
        }

    @Test
    fun `the phone can say an earlier time for data that has the end of the action`() =
        runTest {
            viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
            reply(PhoneReply.NoAnswer)
            reply(WatchAnswer.Refreshed(SENT_AT.plusSeconds(3)))

            assertEquals(mapOf(TARGET to SENT_AT.plusSeconds(3)), viewModel.unsure.value)
        }

    /** The data of the first answer is too early to show the end, and nobody else asks for newer data. */
    @Test
    fun `the watch asks again as soon as the data has the end of the action`() =
        runTest {
            viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
            reply(WatchAnswer.Unknown)
            reply(WatchAnswer.Refreshed(SENT_AT.plusSeconds(30)))
            advanceTimeBy(29_000)
            assertEquals(2, phone.requests.size)

            advanceTimeBy(3_000)

            assertEquals(listOf(WatchRequest.Refresh(TARGET.profile)), phone.requests.drop(2))
            assertEquals(mapOf(TARGET to SENT_AT.plusSeconds(30)), viewModel.unsure.value)
        }

    /** Null means that the action can still start on the phone. */
    @Test
    fun `new data without a promise of the phone does not end the doubt`() =
        runTest {
            viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
            reply(PhoneReply.NoAnswer)
            reply(WatchAnswer.Refreshed(validFrom = null))

            assertEquals(mapOf(TARGET to SENT_AT + ENDS_WITHIN), viewModel.unsure.value)
        }

    @Test
    fun `a lost answer asks one time for new data, and no other end does`() =
        runTest {
            viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
            reply(WatchAnswer.NothingToDo(NoNeed.OVER))
            assertEquals(1, phone.requests.size)

            viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
            reply(PhoneReply.NoAnswer)
            val lost = phone.requests[1] as WatchRequest.Act
            assertEquals(listOf(WatchRequest.Refresh(TARGET.profile, after = lost.id)), phone.requests.drop(2))

            reply(PhoneReply.NoAnswer)
            advanceTimeBy(60_000)
            assertEquals("a second failure ends it", 3, phone.requests.size)
        }

    @Test
    fun `an action that surely changed nothing can run again`() =
        runTest {
            viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
            reply(WatchAnswer.Refused(Refusal.WATCH_LOCKED))

            assertEquals(ActionState.Ended(PhoneEnd.WATCH_LOCKED, target = null), viewModel.state.value)
            assertEquals(emptyMap<Any, Any>(), viewModel.unsure.value)
        }

    @Test
    fun `an answer after the user left the screen does not bring it back`() =
        runTest {
            viewModel.act(TARGET, NotificationAction.ACKNOWLEDGE)
            runCurrent()
            viewModel.close()
            reply(WatchAnswer.Silenced)

            assertNull(viewModel.state.value)
        }

    @Test
    fun `opens the alert on the phone or says that no phone took it`() =
        runTest {
            viewModel.open(TARGET)
            runCurrent()
            assertEquals(listOf(TARGET), phone.opened)
            assertEquals(ActionState.Ended(PhoneEnd.OPENED, target = null), viewModel.state.value)

            phone.isPhoneConnected = false
            viewModel.open(TARGET)
            runCurrent()
            assertEquals(ActionState.Ended(PhoneEnd.NOT_OPENED, target = null), viewModel.state.value)
        }

    private fun TestScope.reply(answer: WatchAnswer) = reply(PhoneReply.Answered(answer))

    private fun TestScope.reply(reply: PhoneReply) {
        runCurrent()
        phone.answerTo(phone.requests.lastIndex).complete(reply)
        runCurrent()
    }
}
