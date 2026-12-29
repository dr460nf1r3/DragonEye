package org.dr460nf1r3.dragoneye.wear.tile

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.wear.WatchState

/** A short text for each surface, and what the user can do for a surface with more space. */
data class StateWords(
    @get:StringRes val title: Int,
    /** Null if there is nothing to do. */
    @get:StringRes val hint: Int?,
    val mark: Severity = Severity.NEUTRAL,
)

/**
 * The only words for what the watch knows. The list, the screen of an alert, the dimmed display, the tile and the
 * complication all use them, so no surface can call something good news that the watch does not know.
 */
val WatchState.words: StateWords
    get() =
        when (this) {
            WatchState.Missing -> {
                StateWords(title = R.string.state_missing, hint = R.string.state_missing_hint)
            }

            WatchState.UpdateWatch -> {
                StateWords(
                    title = R.string.state_update_watch,
                    hint = R.string.state_update_hint,
                    mark = Severity.WARNING,
                )
            }

            WatchState.UpdatePhone -> {
                StateWords(
                    title = R.string.state_update_phone,
                    hint = R.string.state_update_hint,
                    mark = Severity.WARNING,
                )
            }

            WatchState.Unreadable -> {
                UNREADABLE
            }

            WatchState.OtherProfile -> {
                StateWords(title = R.string.state_other_profile, hint = R.string.state_other_profile_hint)
            }

            WatchState.Suppressed -> {
                StateWords(title = R.string.state_suppressed, hint = R.string.state_suppressed_hint)
            }

            WatchState.Over -> {
                StateWords(title = R.string.state_over, hint = R.string.state_over_hint)
            }

            is WatchState.Nameless -> {
                words
            }

            is WatchState.NotRead -> {
                problem?.words ?: StateWords(title = R.string.state_not_read, hint = R.string.state_not_read_hint)
            }

            is WatchState.Old -> {
                StateWords(title = R.string.state_old, hint = R.string.state_old_hint)
            }

            is WatchState.Incomplete -> {
                StateWords(title = R.string.state_part, hint = R.string.state_part_hint)
            }

            is WatchState.Empty -> {
                StateWords(title = R.string.state_no_alerts, hint = null, mark = Severity.OK)
            }

            is WatchState.Active -> {
                StateWords(title = R.string.tile_title, hint = null)
            }
        }

private val UNREADABLE =
    StateWords(title = R.string.state_unreadable, hint = R.string.state_unreadable_hint, mark = Severity.WARNING)

/** Why old data is not newer. Null if only time has passed. */
val WatchState.Old.reason: StateWords?
    get() = if (isReadable) alerts.reading.problem?.words else UNREADABLE

private val WatchState.Nameless.words: StateWords
    get() =
        if (isAppLocked) {
            StateWords(title = R.string.state_locked, hint = R.string.state_locked_hint)
        } else {
            StateWords(title = R.string.state_nameless, hint = R.string.state_nameless_hint)
        }

private val ReadProblem.words: StateWords
    get() =
        when (this) {
            ReadProblem.SIGNED_OUT -> {
                StateWords(
                    title = R.string.state_signed_out,
                    hint = R.string.state_signed_out_hint,
                    mark = Severity.WARNING,
                )
            }

            ReadProblem.UNREACHABLE -> {
                StateWords(
                    title = R.string.state_unreachable,
                    hint = R.string.state_unreachable_hint,
                    mark = Severity.WARNING,
                )
            }

            ReadProblem.GONE, ReadProblem.CONFIDENTIAL, ReadProblem.UNSUPPORTED, ReadProblem.FAILED -> {
                StateWords(title = R.string.state_failed, hint = R.string.state_failed_hint, mark = Severity.WARNING)
            }
        }
