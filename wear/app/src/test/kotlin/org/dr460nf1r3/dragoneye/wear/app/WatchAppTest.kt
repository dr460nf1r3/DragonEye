package org.dr460nf1r3.dragoneye.wear.app

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performRotaryScrollInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer
import org.dr460nf1r3.dragoneye.core.wear.WatchContent
import org.dr460nf1r3.dragoneye.core.wear.WatchLock
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakePhoneLink
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_LARGE
import org.dr460nf1r3.dragoneye.wear.app.action.ActionViewModel
import org.dr460nf1r3.dragoneye.wear.app.alerts.AlertsViewModel
import org.dr460nf1r3.dragoneye.wear.app.place.PlacesViewModel
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

private const val DISK = "DiskFull"
private val TARGET = PhoneTarget(SAMPLE_WATCH_ALERTS.profile, SAMPLE_WATCH_ALERT.fingerprint)

/** The way of a user through the app, with a phone that the test answers for. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = WATCH_LARGE)
class WatchAppTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val phone = FakePhoneLink()
    private val clock = FakeClock(SAMPLE_WATCH_ALERTS.reading.last!!.readAt)

    @Before
    fun openApp() {
        phone.data.value = PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS))
        val places = PlacesViewModel()
        val alerts = AlertsViewModel(phone, clock)
        val action = ActionViewModel(phone) { WatchLock.UNLOCKED }
        compose.setContent { WatchApp(places, alerts, action) }
    }

    @Test
    fun `acknowledges an alert and takes it back`() {
        tap(DISK)
        tap("Acknowledge")
        shows("Phone is working")
        val act = phone.requests.single() as WatchRequest.Act
        assertEquals(NotificationAction.ACKNOWLEDGE to TARGET.alert, act.action to act.alert)

        answer(WatchAnswer.Silenced)
        shows("Acknowledged")
        compose.onNode(hasContentDescription("10 seconds left to undo"), useUnmergedTree = true).assertExists()
        compose.onNode(hasText("Undo")).performSemanticsAction(SemanticsActions.OnClick)
        shows("Undoing")
        assertEquals(WatchRequest.Undo(act.id, WatchLock.UNLOCKED), phone.requests.last())

        answer(WatchAnswer.TakenBack)
        shows("Undone")
    }

    @Test
    fun `silences an alert for one hour and comes back to it when the undo is over`() {
        tap(DISK)
        tap("Silence 1h")
        assertEquals(
            NotificationAction.SILENCE_ONE_HOUR,
            (phone.requests.single() as WatchRequest.Act).action,
        )
        answer(WatchAnswer.Silenced)
        shows("Silenced for 1 hour")

        pass(Duration.ofSeconds(11))
        shows("The disk of db-1 is full")
    }

    @Test
    fun `a lost answer offers the phone and no second try`() {
        tap(DISK)
        tap("Acknowledge")
        phone.answerTo(0).complete(PhoneReply.NoAnswer)
        shows("No answer from the phone")
        tap("Open on phone")
        assertEquals(listOf(TARGET), phone.opened)

        pass(Duration.ofSeconds(6))
        shows("The last action has no result yet")
        compose.onNodeWithText("Acknowledge").assertDoesNotExist()
        compose.onNodeWithText("Silence 1h").assertDoesNotExist()

        show(SAMPLE_WATCH_ALERTS.readLater())
        shows("Acknowledge")
    }

    @Test
    fun `back closes the result first and then the alert`() {
        tap(DISK)
        tap("Acknowledge")
        answer(WatchAnswer.NothingToDo)
        shows("Close")

        goBack()
        shows("The disk of db-1 is full")

        goBack()
        shows("Refresh")
    }

    @Test
    fun `an alert that ends while it is open says so`() {
        tap(DISK)
        show(SAMPLE_WATCH_ALERTS.with(alerts = emptyList()))

        shows("Alert is over")
        compose.onNodeWithText("Acknowledge").assertDoesNotExist()
    }

    @Test
    fun `the app lock of the phone hides an open alert`() {
        tap(DISK)
        show(SAMPLE_WATCH_ALERTS.with(alerts = null))

        shows("Names are hidden")
        compose.onNodeWithText(DISK).assertDoesNotExist()
    }

    @Test
    fun `an acknowledged alert has no action that the phone would refuse`() {
        show(SAMPLE_WATCH_ALERTS.with(listOf(SAMPLE_WATCH_ALERT.copy(isSilenced = true))))
        tap(DISK)

        shows("Silenced")
        compose.onNodeWithText("Acknowledge").assertDoesNotExist()
        compose.onNodeWithText("Silence 1h").assertDoesNotExist()
    }

    @Test
    fun `chooses another profile`() {
        val work = SAMPLE_WATCH_ALERTS.copy(profile = ProfileId("work"), name = "Work", isActive = false)
        val alert = SAMPLE_WATCH_ALERT.copy(name = "QueueLong")
        phone.data.value = PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS, work.with(listOf(alert))))

        tap(SAMPLE_WATCH_ALERTS.name!!)
        tap("Work")

        shows("QueueLong")
    }

    @Test
    fun `asks for new data when the user opens the app and shows why it got none`() {
        clock.pass(Duration.ofMinutes(5))
        tap("Refresh")
        phone.answerTo(0).complete(PhoneReply.NoPhone)

        shows("No phone")
        shows(DISK)
    }

    @Test
    fun `a sign-out on the phone removes an open alert`() {
        tap(DISK)
        show(SAMPLE_WATCH_ALERTS.copy(reading = Reading(problem = ReadProblem.SIGNED_OUT)))
        compose.onNodeWithText(DISK).assertDoesNotExist()
        shows("Sign in on the phone.")
    }

    @Test
    fun `the crown scrolls the list`() {
        show(SAMPLE_WATCH_ALERTS.with(List(20) { numbered(it) }))
        compose.onNodeWithText("Alert 0").assertIsDisplayed()

        compose.onRoot().performRotaryScrollInput { repeat(5) { rotateToScrollVertically(200f) } }
        compose.waitForIdle()

        compose.onNodeWithText("Alert 0").assertDoesNotExist()
    }

    @Test
    fun `TalkBack reads an alert as one element with its severity and its age`() {
        compose.onNode(isHeading() and hasText("Alerts")).assertExists()
        val row = compose.onNode(hasText(DISK) and hasText("Critical", substring = true))

        row.assertHasClickAction()
        row.performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(isHeading() and hasText(DISK)).assertExists()
    }

    private fun tap(text: String) {
        shows(text)
        compose.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private fun goBack() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    // The view models wait on the main thread, whose clock is not the one of Compose.
    private fun pass(time: Duration) {
        shadowOf(Looper.getMainLooper()).idleFor(time)
        compose.waitForIdle()
    }

    private fun shows(text: String) {
        compose.waitForIdle()
        val matching = hasText(text)
        if (compose.onAllNodes(matching).fetchSemanticsNodes().isEmpty()) {
            compose.onNode(hasScrollAction()).performScrollToNode(matching)
        }
        compose.onNode(matching).assertExists()
    }

    private fun show(alerts: WatchAlerts) {
        phone.data.value = PhoneData.Alerts(listOf(alerts))
        compose.waitForIdle()
    }

    private fun answer(answer: WatchAnswer) {
        phone.answerTo(phone.requests.lastIndex).complete(PhoneReply.Answered(answer))
        compose.waitForIdle()
    }

    private fun numbered(number: Int) =
        SAMPLE_WATCH_ALERT.copy(fingerprint = Fingerprint("%016x".format(number)), name = "Alert $number")

    private fun WatchAlerts.readLater(): WatchAlerts {
        val last = reading.last!!
        return copy(reading = reading.copy(last = last.copy(readAt = last.readAt.plusSeconds(1))))
    }

    // Null for the app lock.
    private fun WatchAlerts.with(alerts: List<WatchAlert>?): WatchAlerts {
        val last = reading.last!!
        val details = alerts?.let { WatchContent.Details(it, total = it.size) }
        return copy(reading = reading.copy(last = last.copy(value = last.value.copy(details = details))))
    }
}
