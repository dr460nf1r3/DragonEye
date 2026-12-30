package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.app.action.words
import org.dr460nf1r3.dragoneye.wear.app.look.TextLine
import org.dr460nf1r3.dragoneye.wear.app.look.TextLook
import org.dr460nf1r3.dragoneye.wear.app.look.WatchListScope
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTexts
import org.dr460nf1r3.dragoneye.wear.tile.StateWords
import org.dr460nf1r3.dragoneye.wear.tile.reason
import java.time.Instant
import org.dr460nf1r3.dragoneye.core.look.R as LookR

internal fun WatchAlert.nameIn(texts: WatchTexts): String = name ?: texts.textOf(LookR.string.look_unnamed_alert)

/** The app lock of the phone hides the names of the profiles, so each one has a number that stays. */
internal fun PhoneData.nameOf(
    state: WatchState,
    texts: WatchTexts,
): String {
    val item = state.alerts ?: return texts.textOf(R.string.watch_other_profile)
    val number = (this as? PhoneData.Alerts)?.run { sortedProfiles.indexOf(item) + 1 }
    return item.name ?: texts.textOf(R.string.watch_profile_number, number ?: 1)
}

internal fun WatchState.Known.ageIn(
    texts: WatchTexts,
    now: Instant,
): TextLine {
    val time = texts.timeOf(last.readAt, now = now)
    return if (this is WatchState.Old) {
        TextLine(texts.textOf(R.string.watch_old, time), TextLook.ALARM)
    } else {
        TextLine(texts.textOf(R.string.watch_read_at, time), TextLook.QUIET)
    }
}

/**
 * How old the data of the [state] is, and why the watch has nothing newer. The last attempt of the watch counts more
 * than the one of the phone. TalkBack says it when it changes.
 */
internal fun WatchListScope.age(
    texts: WatchTexts,
    shown: AlertsState.Shown,
    state: WatchState.Known,
) {
    val age = state.ageIn(texts, shown.now)
    text(age.text, age.look, isAnnounced = true)
    (shown.problem?.words ?: (state as? WatchState.Old)?.reason)?.let { trouble(texts, it) }
}

internal fun WatchListScope.trouble(
    texts: WatchTexts,
    words: StateWords,
) {
    text(texts.textOf(words.title), TextLook.ALARM, isAnnounced = true)
    words.hint?.let { text(texts.textOf(it), TextLook.QUIET) }
}
