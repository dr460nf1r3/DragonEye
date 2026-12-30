package org.dr460nf1r3.dragoneye.wear.app.action

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.tile.StateWords
import org.dr460nf1r3.dragoneye.wear.tile.R as StateR

/** How a request to the phone ended, if the user must know it. */
internal enum class PhoneEnd(
    @get:StringRes val title: Int,
    @get:StringRes val hint: Int,
) {
    TAKEN_BACK(R.string.watch_taken_back, R.string.watch_taken_back_hint),
    OPENED(R.string.watch_opened, R.string.watch_opened_hint),
    TOO_LATE(R.string.watch_too_late, R.string.watch_too_late_hint),
    OVER(StateR.string.state_over, StateR.string.state_over_hint),
    SILENCED_BEFORE(R.string.watch_nothing_to_do, R.string.watch_silenced_before_hint),
    SUPPRESSED(StateR.string.state_suppressed, StateR.string.state_suppressed_hint),
    CONFIRM_ON_PHONE(R.string.watch_confirm, R.string.watch_confirm_hint),

    /** The phone wrote and got no answer. */
    UNKNOWN(R.string.watch_unknown, R.string.watch_unknown_hint),

    /** The phone can have done what the watch asked for. */
    NO_ANSWER(R.string.watch_no_answer, R.string.watch_unknown_hint),

    /** The same for a request that changes nothing. */
    NOT_REFRESHED(R.string.watch_no_answer, R.string.watch_not_refreshed_hint),
    NO_PHONE(R.string.watch_no_phone, R.string.watch_no_phone_hint),
    NOT_OPENED(R.string.watch_not_opened, R.string.watch_no_phone_hint),
    UPDATE_WATCH(StateR.string.state_update_watch, StateR.string.state_update_hint),
    UPDATE_PHONE(StateR.string.state_update_phone, StateR.string.state_update_hint),
    APP_LOCKED(R.string.watch_app_locked, R.string.watch_app_locked_hint),
    TURNED_OFF(R.string.watch_turned_off, R.string.watch_turned_off_hint),
    WATCH_LOCKED(R.string.watch_locked, R.string.watch_locked_hint),
    WATCH_WITHOUT_LOCK(R.string.watch_without_lock, R.string.watch_without_lock_hint),
    NOT_PERMITTED(R.string.watch_not_permitted, R.string.watch_not_permitted_hint),
    WRONG_TIME(R.string.watch_wrong_time, R.string.watch_wrong_time_hint),
    NOT_SAVED(R.string.watch_not_saved, R.string.watch_not_saved_hint),
    PROFILE_GONE(StateR.string.state_profile_gone, StateR.string.state_profile_gone_hint),
    NOT_UNDERSTOOD(R.string.watch_not_understood, StateR.string.state_update_hint),
    SIGNED_OUT(StateR.string.state_signed_out, StateR.string.state_signed_out_hint),
    UNREACHABLE(StateR.string.state_unreachable, StateR.string.state_unreachable_hint),
    FAILED(StateR.string.state_failed, StateR.string.state_failed_hint),

    /** The server answered, and the phone could not give the alerts to the watch. */
    NOT_WRITTEN(R.string.watch_not_written, R.string.watch_not_written_hint),
    ;

    /** The user wanted it, so the screen closes itself. */
    val isWanted: Boolean get() = this == TAKEN_BACK || this == OPENED

    private val isNotNeeded: Boolean get() = this == OVER || this == SILENCED_BEFORE || this == SUPPRESSED

    /** Good news, no news or bad news. */
    val mark: Severity
        get() =
            when {
                isWanted -> Severity.OK
                isNotNeeded -> Severity.INFO
                else -> Severity.WARNING
            }

    /** Alertmanager can have the change, so the watch must not offer it again before it has new data. */
    val isUnsure: Boolean get() = this == UNKNOWN || this == NO_ANSWER

    /** The server of one profile is the reason, and the phone wrote it into the item of this profile. */
    val isOfOneProfile: Boolean get() = this == SIGNED_OUT || this == UNREACHABLE || this == FAILED

    /** Only the phone can go on from here. */
    val isForPhone: Boolean
        get() = isUnsure || this == CONFIRM_ON_PHONE || this == APP_LOCKED || this == SIGNED_OUT || this == TOO_LATE
}

internal val PhoneEnd.words: StateWords
    get() = StateWords(title, hint, mark)
