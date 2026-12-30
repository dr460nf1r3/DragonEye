package org.dr460nf1r3.dragoneye.wear.app.action

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.tooling.preview.devices.WearDevices
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.wear.UNDO_FOR
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.app.look.EdgeAction
import org.dr460nf1r3.dragoneye.wear.app.look.TimeLeft
import org.dr460nf1r3.dragoneye.wear.app.look.WatchList
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTexts
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTheme
import org.dr460nf1r3.dragoneye.wear.app.look.WorkInProgress
import org.dr460nf1r3.dragoneye.wear.app.look.hint
import org.dr460nf1r3.dragoneye.wear.app.look.openOnPhone
import org.dr460nf1r3.dragoneye.wear.app.look.rememberWatchTexts

@Composable
internal fun ActionScreen(
    state: ActionState,
    reactions: ActionReactions,
) {
    val texts = rememberWatchTexts()
    when (state) {
        ActionState.Sending -> {
            WorkInProgress(stringResource(R.string.watch_sending))
        }

        ActionState.TakingBack -> {
            WorkInProgress(stringResource(R.string.watch_undoing))
        }

        ActionState.Opening -> {
            WorkInProgress(stringResource(R.string.watch_opening))
        }

        is ActionState.Done -> {
            WatchList(
                edge = EdgeAction(texts.textOf(R.string.watch_undo), onClick = reactions.onUndo),
                timeLeft = texts.undoTime(state.secondsLeft),
            ) {
                title(text = texts.textOf(state.action.done), mark = Severity.OK, isAnnounced = true)
            }
        }

        is ActionState.Ended -> {
            WatchList(edge = EdgeAction(texts.textOf(R.string.watch_close), onClick = reactions.onClose)) {
                hint(texts, state.end.words, isAnnounced = true)
                state.target?.let { openOnPhone(texts) { reactions.onOpen(it) } }
            }
        }
    }
}

private fun WatchTexts.undoTime(secondsLeft: Int) =
    TimeLeft(
        share = secondsLeft / UNDO_FOR.inWholeSeconds.toFloat(),
        description = countOf(text = R.plurals.watch_undo_left, count = secondsLeft),
    )

private val NotificationAction.done: Int
    get() =
        when (this) {
            NotificationAction.ACKNOWLEDGE -> R.string.watch_acknowledged
            NotificationAction.SILENCE_ONE_HOUR -> R.string.watch_silenced_hour
        }

private val ActionState.feeling: HapticFeedbackType?
    get() =
        when (this) {
            is ActionState.Done -> HapticFeedbackType.Confirm
            is ActionState.Ended -> if (end.isWanted) HapticFeedbackType.Confirm else HapticFeedbackType.Reject
            ActionState.Opening, ActionState.Sending, ActionState.TakingBack -> null
        }

/** Lets the user feel the result one time, also if no [ActionScreen] shows it. */
@Composable
internal fun ActionHaptics(state: ActionState?) {
    val haptics = LocalHapticFeedback.current
    val feeling = state?.feeling
    SideEffect(feeling) {
        feeling?.let(haptics::performHapticFeedback)
    }
}

@Preview(device = WearDevices.LARGE_ROUND)
@Composable
internal fun ActionScreenPreview() {
    WatchTheme {
        ActionScreen(ActionState.Done(NotificationAction.ACKNOWLEDGE, secondsLeft = 9), ActionReactions())
    }
}
