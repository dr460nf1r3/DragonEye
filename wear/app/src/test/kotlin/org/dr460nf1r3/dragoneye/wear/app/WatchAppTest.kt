package org.dr460nf1r3.dragoneye.wear.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performRotaryScrollInput
import androidx.compose.ui.test.performSemanticsAction
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.wear.ENDS_WITHIN
import org.dr460nf1r3.dragoneye.core.wear.NoNeed
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer
import org.dr460nf1r3.dragoneye.core.wear.WatchLock
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_LARGE
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

private const val DISK = "DiskFull"
private const val HOUR = 3600L
private val TARGET = PhoneTarget(SAMPLE_WATCH_ALERTS.profile, SAMPLE_WATCH_ALERT.fingerprint)

/** The way of a user through the app. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = WATCH_LARGE)
class WatchAppTest : WatchAppUser() {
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

    /** The phone reads the alerts before it writes the silence, and can lose the answer after that. */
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

        show(SAMPLE_WATCH_ALERTS.readLater(seconds = 1))
        shows("The last action has no result yet")

        answerRefreshed(seconds = 3)
        shows("The last action has no result yet")

        show(SAMPLE_WATCH_ALERTS.readLater(seconds = 3))
        shows("Acknowledge")
    }

    /** The connection is away, so nobody can say when the action ended. */
    @Test
    fun `a lost answer without a refresh ends with data from a time when the phone cannot act any more`() {
        tap(DISK)
        tap("Acknowledge")
        reply(PhoneReply.NoAnswer)
        phone.answerTo(1).complete(PhoneReply.NoAnswer)
        tap("Close")

        show(SAMPLE_WATCH_ALERTS.readLater(seconds = ENDS_WITHIN.seconds - 1))
        shows("The last action has no result yet")

        show(SAMPLE_WATCH_ALERTS.readLater(seconds = ENDS_WITHIN.seconds))
        shows("Acknowledge")
    }

    @Test
    fun `an alert that another one suppresses is not over`() {
        tap(DISK)
        val gone = SAMPLE_WATCH_ALERTS.with(emptyList())
        val last = gone.reading.last!!
        val details = last.value.details!!.copy(suppressed = listOf(SAMPLE_WATCH_ALERT.fingerprint))
        val content = last.value.copy(details = details, suppressed = 1)
        show(gone.copy(reading = Reading(last.copy(value = content))))

        announces("Alert is suppressed")
        hides("Alert is over")
    }

    @Test
    fun `back closes the result first and then the alert`() {
        tap(DISK)
        tap("Acknowledge")
        answer(WatchAnswer.NothingToDo(NoNeed.OVER))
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
        announces("Alert is over")
        compose.onNodeWithText("Acknowledge").assertDoesNotExist()
    }

    @Test
    fun `the app lock of the phone hides an open alert`() {
        tap(DISK)
        show(SAMPLE_WATCH_ALERTS.with(alerts = null).copy(isAppLocked = true))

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

    @Test
    fun `an open alert stays when the phone changes its profile, and its actions mean its own profile`() {
        tap(DISK)
        val work = SAMPLE_WATCH_ALERTS.copy(profile = ProfileId("work"), name = "Work")
        val home = SAMPLE_WATCH_ALERTS.copy(isActive = false)
        show(PhoneData.Alerts(listOf(work.with(emptyList()), home)))
        shows("The disk of db-1 is full")

        tap("Acknowledge")
        val act = phone.requests.last() as WatchRequest.Act
        assertEquals(TARGET, PhoneTarget(act.profile, act.alert))
    }

    @Test
    fun `an open alert of another profile has the age of its own data`() {
        tap(DISK)
        val last = SAMPLE_WATCH_ALERTS.reading.last!!
        val old = Reading(last.copy(readAt = last.readAt.minusSeconds(HOUR)))
        val work = SAMPLE_WATCH_ALERTS.copy(profile = ProfileId("work"), name = "Work")
        show(PhoneData.Alerts(listOf(work, SAMPLE_WATCH_ALERTS.copy(isActive = false, reading = old))))

        shows("The disk of db-1 is full")
        announces("Old, as of")
    }

    @Test
    fun `without the item of the active profile the user can choose another one`() {
        val work = SAMPLE_WATCH_ALERTS.copy(profile = ProfileId("work"), name = "Work", isActive = false)
        show(PhoneData.Alerts(listOf(work), isComplete = false))
        shows("Alerts not fetched")
        hides(DISK)

        tap("Profile")
        tap("Work")
        shows(DISK)
    }

    /** The user does not look at the watch and waits for the result. */
    @Test
    fun `TalkBack says the result of an action without a touch`() {
        tap(DISK)
        tap("Acknowledge")
        announces("Phone is working")
        answer(WatchAnswer.Silenced)
        announces("Acknowledged")

        tap("Undo")
        answer(WatchAnswer.TooLate)
        announces("Too late to undo")
    }

    private fun numbered(number: Int) =
        SAMPLE_WATCH_ALERT.copy(fingerprint = Fingerprint("%016x".format(number)), name = "Alert $number")
}
