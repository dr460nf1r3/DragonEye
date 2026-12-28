package org.dr460nf1r3.dragoneye.wear.app.action

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_LARGE
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_SMALL
import org.dr460nf1r3.dragoneye.wear.app.LARGEST
import org.dr460nf1r3.dragoneye.wear.app.appPicture
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val TARGET = PhoneTarget(SAMPLE_WATCH_ALERTS.profile, SAMPLE_WATCH_ALERT.fingerprint)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ActionScreenScreenshotTest {
    private val done = ActionState.Done(NotificationAction.ACKNOWLEDGE, secondsLeft = 9)
    private val lost = ActionState.Ended(PhoneEnd.NO_ANSWER, TARGET)

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun sending() = capture("ActionScreen_sending", ActionState.Sending, felt = null)

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `opening in German`() = capture("ActionScreen_opening_german", ActionState.Opening, felt = null)

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `undo on a small display`() = capture("ActionScreen_undo_small", done, HapticFeedbackType.Confirm)

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `undo on a large display`() = capture("ActionScreen_undo_large", done, HapticFeedbackType.Confirm)

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `undo in German`() {
        val silenced = ActionState.Done(NotificationAction.SILENCE_ONE_HOUR, secondsLeft = 10)
        capture("ActionScreen_undo_german", silenced, HapticFeedbackType.Confirm)
    }

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL)
    fun `undo in German with the normal font`() =
        capture("ActionScreen_undo_german_normal_font", done, HapticFeedbackType.Confirm)

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `taken back`() =
        capture(
            "ActionScreen_taken_back",
            ActionState.Ended(PhoneEnd.TAKEN_BACK, target = null),
            HapticFeedbackType.Confirm,
        )

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `lost answer`() = capture("ActionScreen_no_answer", lost, HapticFeedbackType.Reject)

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `lost answer in German`() = capture("ActionScreen_no_answer_german", lost, HapticFeedbackType.Reject)

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `end of the lost answer in German`() =
        capture(
            name = "ActionScreen_no_answer_end_german",
            state = lost,
            felt = HapticFeedbackType.Reject,
            isAtEnd = true,
        )

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `refused action`() {
        val refused = ActionState.Ended(PhoneEnd.WATCH_WITHOUT_LOCK, target = null)
        capture("ActionScreen_refused", refused, HapticFeedbackType.Reject)
    }

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `action that the alert does not need`() {
        val silenced = ActionState.Ended(PhoneEnd.SILENCED_BEFORE, target = null)
        capture("ActionScreen_silenced_before", silenced, HapticFeedbackType.Reject)
    }

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `phone without space in German`() {
        val notSaved = ActionState.Ended(PhoneEnd.NOT_SAVED, target = null)
        capture("ActionScreen_not_saved_german", notSaved, HapticFeedbackType.Reject)
    }

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL)
    fun `different clocks in German`() {
        val wrong = ActionState.Ended(PhoneEnd.WRONG_TIME, target = null)
        capture("ActionScreen_wrong_time_german", wrong, HapticFeedbackType.Reject)
    }

    // A user who looks away feels whether it worked.
    private fun capture(
        name: String,
        state: ActionState,
        felt: HapticFeedbackType?,
        isAtEnd: Boolean = false,
    ) {
        val haptics = FeltHaptics()
        val hasClock = !isAtEnd && state !is ActionState.Done
        appPicture(name = name, haptics = haptics, isAtEnd = isAtEnd, hasClock = hasClock) {
            ActionHaptics(state)
            ActionScreen(state, ActionReactions())
        }
        assertEquals(listOfNotNull(felt), haptics.felt)
    }
}
