package org.dr460nf1r3.dragoneye.wear.app

import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.Refusal
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_LARGE
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Where the watch has nothing to show or could not do something, it says why, and what helps. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = WATCH_LARGE)
class WatchAppReasonsTest : WatchAppUser() {
    @Test
    fun `without any item the watch says that the phone works, and then why it got nothing`() {
        show(PhoneData.Missing)
        shows("Nothing from the phone")

        tap("Refresh")
        shows("Phone is working")
        compose.onNodeWithText("Nothing from the phone").assertDoesNotExist()
        assertEquals(WatchRequest.Refresh(), phone.requests.single())
        reply(PhoneReply.NoPhone)
        shows("No phone")

        tap("Refresh")
        reply(PhoneReply.UpdatePhone)
        shows("Update the phone")
    }

    @Test
    fun `TalkBack says that the phone works and how the first request ends`() {
        show(PhoneData.Missing)
        tap("Refresh")
        announces("Phone is working")
        reply(PhoneReply.NoPhone)
        announces("No phone")

        show(SAMPLE_WATCH_ALERTS.copy(reading = Reading()))
        announces("Alerts not fetched")
    }

    @Test
    fun `TalkBack says how a refresh ends`() {
        tap("Refresh")
        announces("Refreshing")
        reply(PhoneReply.NoPhone)
        announces("No phone")
        val result = hasText("Refresh") and hasStateDescription("No phone")
        compose.onNode(result).assertExists()

        show(SAMPLE_WATCH_ALERTS.readLater(seconds = 1))
        announces("As of")
        compose.onNode(result).assertDoesNotExist()
    }

    @Test
    fun `the watch says which part did not work`() {
        tap("DiskFull")
        tap("Acknowledge")
        answer(WatchAnswer.Refused(Refusal.WRONG_TIME))
        shows("Clocks differ")
        tap("Close")
        goBack()

        tap("Refresh")
        answer(WatchAnswer.NotWritten)
        shows("Phone could not send")
        hides("Server error")
    }

    @Test
    fun `an alert has its actions again if only the answer was lost`() {
        tap("DiskFull")
        tap("Acknowledge")
        show(SAMPLE_WATCH_ALERTS.readLater(seconds = 1))
        reply(PhoneReply.NoAnswer)
        shows("No answer from the phone")
        answerRefreshed(seconds = 1)

        tap("Close")
        shows("Acknowledge")
    }

    @Test
    fun `missing names are only the work of the app lock while it is on`() {
        val hidden = SAMPLE_WATCH_ALERTS.with(alerts = null)
        tap("DiskFull")
        listOf(false, null).forEach { isAppLocked ->
            show(hidden.copy(isAppLocked = isAppLocked))
            shows("The phone has not sent the names.")
            compose.onNodeWithText("Names are hidden").assertDoesNotExist()
        }
        goBack()
        shows("The phone has not sent the names.")

        show(hidden.copy(isAppLocked = true))
        shows("The app lock of the phone is on.")
    }

    /** The lock is a setting, so it does not help to unlock the app. */
    @Test
    fun `an action that the app lock refused goes on at the phone`() {
        tap("DiskFull")
        tap("Acknowledge")
        answer(WatchAnswer.Refused(Refusal.APP_LOCKED))

        shows("Do this on the phone.")
        tap("Open on phone")
        assertEquals("00000000000000a1", phone.opened.single().run { alert?.value })
    }

    @Test
    fun `a phone without a profile does not say that somebody deleted one`() {
        show(PhoneData.Missing)
        tap("Refresh")
        answer(WatchAnswer.Refused(Refusal.NO_PROFILE))

        shows("Connect the phone, open DragonEye there and add a profile.")
    }
}
