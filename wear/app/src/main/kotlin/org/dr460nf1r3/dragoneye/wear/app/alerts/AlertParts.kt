package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.app.action.words
import org.dr460nf1r3.dragoneye.wear.app.look.TextLook
import org.dr460nf1r3.dragoneye.wear.app.look.WatchListScope
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTexts
import org.dr460nf1r3.dragoneye.wear.tile.reason
import org.dr460nf1r3.dragoneye.core.look.R as LookR

internal fun WatchAlert.nameIn(texts: WatchTexts): String = name ?: texts.textOf(LookR.string.look_unnamed_alert)

/** The app lock of the phone hides the names of the profiles, so each one has a number that stays. */
internal fun AlertsState.Shown.nameOf(
    texts: WatchTexts,
    alerts: WatchAlerts,
): String = alerts.name ?: texts.textOf(R.string.watch_profile_number, sortedProfiles.indexOf(alerts) + 1)

/** Whether the user must know whose alerts these are. */
internal val AlertsState.Shown.isProfileNeeded: Boolean
    get() = data is PhoneData.Alerts && data.profiles.isNotEmpty() && !data.isOnlyProfile

/**
 * How old the data of the [state] is, and why the watch has nothing newer. The last attempt of the watch counts more
 * than the one of the phone. TalkBack says it when it changes.
 */
internal fun WatchListScope.age(
    texts: WatchTexts,
    shown: AlertsState.Shown,
    state: WatchState.Known,
) {
    val time = texts.timeOf(state.last.readAt, now = shown.now)
    if (state is WatchState.Old) {
        text(texts.textOf(R.string.watch_old, time), TextLook.ALARM, isAnnounced = true)
    } else {
        text(texts.textOf(R.string.watch_read_at, time), TextLook.QUIET, isAnnounced = true)
    }
    val trouble = shown.problem?.words ?: (state as? WatchState.Old)?.reason ?: return
    text(texts.textOf(trouble.title), TextLook.ALARM, isAnnounced = true)
    trouble.hint?.let { text(texts.textOf(it), TextLook.QUIET) }
}
