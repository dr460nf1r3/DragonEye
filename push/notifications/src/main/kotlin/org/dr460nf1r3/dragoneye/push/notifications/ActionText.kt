package org.dr460nf1r3.dragoneye.push.notifications

import androidx.annotation.StringRes

internal enum class ActionText(
    @get:StringRes val title: Int,
    @get:StringRes val running: Int,
    /** Has a place for the reason. */
    @get:StringRes val failed: Int,
) {
    ACKNOWLEDGE(
        title = R.string.notifications_acknowledge,
        running = R.string.notifications_acknowledging,
        failed = R.string.notifications_not_acknowledged,
    ),
    SILENCE(
        title = R.string.notifications_silence,
        running = R.string.notifications_silencing,
        failed = R.string.notifications_not_silenced,
    ),
    UNDO(
        title = R.string.notifications_undo,
        running = R.string.notifications_undoing,
        failed = R.string.notifications_not_undone,
    ),
    EXTEND_ONE_HOUR(
        title = R.string.notifications_extend_one_hour,
        running = R.string.notifications_extending,
        failed = R.string.notifications_not_extended,
    ),
    EXTEND_FOUR_HOURS(
        title = R.string.notifications_extend_four_hours,
        running = R.string.notifications_extending,
        failed = R.string.notifications_not_extended,
    ),
    EXPIRE(
        title = R.string.notifications_end_now,
        running = R.string.notifications_undoing,
        failed = R.string.notifications_not_ended,
    ),
    RESTORE(
        title = R.string.notifications_undo,
        running = R.string.notifications_restoring,
        failed = R.string.notifications_not_undone,
    ),
}
