package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.look.look
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.app.look.TextLook
import org.dr460nf1r3.dragoneye.wear.app.look.WatchListScope
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTexts
import org.dr460nf1r3.dragoneye.wear.app.look.openOnPhone
import org.dr460nf1r3.dragoneye.wear.tile.words
import java.time.Instant

/** Says that the watch does not have all alerts of the [state]. */
internal fun WatchListScope.part(
    texts: WatchTexts,
    state: WatchState.Known,
) {
    if (state is WatchState.Incomplete) text(texts.textOf(state.words.title), TextLook.QUIET)
}

/** The alerts of one profile, or only their number if the watch does not have the names. */
internal fun WatchListScope.alerts(
    texts: WatchTexts,
    state: WatchState.Known,
    now: Instant,
    isInGroup: Boolean,
    reactions: AlertsReactions,
) {
    val details = state.last.value.details
    if (details == null) {
        state.counts.forEach { (severity, count) -> count(texts.textOf(severity.title), count, severity.look) }
    } else {
        val (silenced, active) = details.alerts.partition { it.isSilenced }
        val rows = AlertRows(texts = texts, profile = state.alerts.profile, now = now, onAlert = reactions.onAlert)
        active.forEach { row(rows, it) }
        if (silenced.isNotEmpty()) section(texts.textOf(R.string.watch_silenced), isInGroup)
        silenced.forEach { row(rows, it) }
        if (details.total > details.alerts.size) {
            text(texts.textOf(R.string.watch_part, details.alerts.size, details.total), TextLook.QUIET)
            openOnPhone(texts) { reactions.onPhone(PhoneTarget(state.alerts.profile, alert = null)) }
        }
    }
}

/** What the rows of one profile have in common. */
private data class AlertRows(
    val texts: WatchTexts,
    val profile: ProfileId,
    val now: Instant,
    val onAlert: (PhoneTarget) -> Unit,
)

// Two profiles can have an alert with the same fingerprint, so the key of the list has both.
private fun WatchListScope.row(
    rows: AlertRows,
    alert: WatchAlert,
) {
    val texts = rows.texts
    val target = PhoneTarget(rows.profile, alert.fingerprint)
    button(
        label = alert.nameIn(texts),
        hint =
            texts.textOf(
                R.string.watch_row,
                texts.textOf(alert.severity.title),
                texts.ageOf(alert.startedAt, now = rows.now),
            ),
        mark = alert.severity.look,
        key = target.toUri(),
    ) { rows.onAlert(target) }
}

/** Why names are missing, one time for all profiles, and the way to them. It opens the profile with the worst alert. */
internal fun WatchListScope.end(
    texts: WatchTexts,
    states: List<WatchState>,
    onPhone: (PhoneTarget) -> Unit,
) {
    val nameless = states.filterIsInstance<WatchState.Known>().filter { it.last.value.details == null }
    val first = nameless.firstOrNull() ?: return
    val why = WatchState.Nameless(isAppLocked = nameless.any { it.alerts.isAppLocked == true }).words
    why.hint?.let { text(texts.textOf(it), TextLook.QUIET) }
    openOnPhone(texts) { onPhone(PhoneTarget(first.alerts.profile, alert = null)) }
}
