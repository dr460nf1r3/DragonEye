package org.dr460nf1r3.dragoneye.wear.app.alerts

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.app.look.TextLook
import org.dr460nf1r3.dragoneye.wear.app.look.WatchListScope
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTexts
import org.dr460nf1r3.dragoneye.core.look.R as LookR

internal fun WatchAlert.nameIn(texts: WatchTexts): String = name ?: texts.textOf(LookR.string.look_unnamed_alert)

/** The app lock of the phone hides the names of the profiles, so each one has a number that stays. */
internal fun AlertsState.Shown.nameOf(
    texts: WatchTexts,
    alerts: WatchAlerts,
): String = alerts.name ?: texts.textOf(R.string.watch_profile_number, sortedProfiles.indexOf(alerts) + 1)

/** Why the watch has no names. An older app on the phone does not say it. */
@get:StringRes
internal val AlertsState.Shown.whyNoNames: Int
    get() = if (alerts.isAppLocked == true) R.string.watch_hidden_hint else R.string.watch_names_missing_hint

/** How old the data is, and why the watch has nothing newer. */
internal fun WatchListScope.age(
    texts: WatchTexts,
    state: AlertsState.Shown,
) {
    val last = state.alerts.reading.last ?: return
    val time = texts.timeOf(last.readAt, now = state.now)
    if (state.isCurrent) {
        text(texts.textOf(R.string.watch_read_at, time), TextLook.QUIET)
    } else {
        text(texts.textOf(R.string.watch_old, time), TextLook.ALARM)
    }
    state.trouble?.let { trouble ->
        text(texts.textOf(trouble.title), TextLook.ALARM)
        text(texts.textOf(trouble.hint), TextLook.QUIET)
    }
}
