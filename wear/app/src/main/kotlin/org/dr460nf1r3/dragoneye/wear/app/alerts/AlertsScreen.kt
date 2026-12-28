package org.dr460nf1r3.dragoneye.wear.app.alerts

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.tooling.preview.devices.WearDevices
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.look.look
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchContent
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.app.action.words
import org.dr460nf1r3.dragoneye.wear.app.look.EdgeAction
import org.dr460nf1r3.dragoneye.wear.app.look.TextLook
import org.dr460nf1r3.dragoneye.wear.app.look.WatchList
import org.dr460nf1r3.dragoneye.wear.app.look.WatchListScope
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTexts
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTheme
import org.dr460nf1r3.dragoneye.wear.app.look.hint
import org.dr460nf1r3.dragoneye.wear.app.look.openOnPhone
import org.dr460nf1r3.dragoneye.wear.app.look.rememberWatchTexts
import org.dr460nf1r3.dragoneye.wear.tile.words

/** Shows nothing while the watch reads, because a text for some milliseconds only flickers. */
@Composable
internal fun AlertsScreen(
    state: AlertsState,
    reactions: AlertsReactions,
) {
    val texts = rememberWatchTexts()
    when (state) {
        AlertsState.Loading -> {
            ScreenScaffold {}
        }

        is AlertsState.Shown -> {
            val edge = refreshAction(texts, state, reactions.onRefresh).takeIf { state.state.isRefreshable }
            WatchList(edge) {
                profile(texts, state, reactions.onProfiles)
                val known = state.state as? WatchState.Known
                if (known == null) {
                    unread(texts, state)
                } else {
                    read(texts = texts, shown = state, state = known, reactions = reactions)
                }
            }
        }
    }
}

private fun refreshAction(
    texts: WatchTexts,
    shown: AlertsState.Shown,
    onRefresh: () -> Unit,
) = EdgeAction(
    label = texts.textOf(if (shown.isRefreshing) R.string.watch_refreshing else R.string.watch_refresh),
    result = shown.problem?.let { texts.textOf(it.title) },
    isAnnounced = true,
    isEnabled = !shown.isRefreshing,
    onClick = onRefresh,
)

private fun WatchListScope.profile(
    texts: WatchTexts,
    shown: AlertsState.Shown,
    onProfiles: () -> Unit,
) {
    if (shown.isProfileNeeded) {
        val label = texts.textOf(R.string.watch_profiles)
        val alerts = shown.state.alerts
        val hint = label.takeIf { alerts != null }
        button(alerts?.let { shown.nameOf(texts, it) } ?: label, hint = hint, onClick = onProfiles)
    }
}

private fun WatchListScope.unread(
    texts: WatchTexts,
    shown: AlertsState.Shown,
) = if (shown.isRefreshing) {
    title(texts.textOf(R.string.watch_sending), isAnnounced = true)
} else {
    hint(texts, shown.problem?.words ?: shown.state.words, isAnnounced = true)
}

private fun WatchListScope.read(
    texts: WatchTexts,
    shown: AlertsState.Shown,
    state: WatchState.Known,
    reactions: AlertsReactions,
) {
    val content = state.last.value
    val details = content.details
    val isEmpty = content.counts.isEmpty() && details?.alerts.isNullOrEmpty()
    if (isEmpty) {
        title(texts.textOf(state.words.title), state.words.mark)
    } else {
        title(
            texts.textOf(R.string.watch_alerts),
        )
    }
    age(texts, shown, state)
    if (state is WatchState.Incomplete) text(texts.textOf(state.words.title), TextLook.QUIET)
    if (details == null) {
        hidden(texts = texts, state = state, content = content, onPhone = reactions.onPhone)
    } else {
        rows(texts = texts, state = shown, details = details, reactions = reactions)
    }
}

private fun WatchListScope.hidden(
    texts: WatchTexts,
    state: WatchState.Known,
    content: WatchContent,
    onPhone: () -> Unit,
) {
    content.counts.forEach { (severity, count) -> count(texts.textOf(severity.title), count, severity.look) }
    val why = WatchState.Nameless(isAppLocked = state.alerts.isAppLocked == true).words
    why.hint?.let { text(texts.textOf(it), TextLook.QUIET) }
    openOnPhone(texts, onPhone)
}

private fun WatchListScope.rows(
    texts: WatchTexts,
    state: AlertsState.Shown,
    details: WatchContent.Details,
    reactions: AlertsReactions,
) {
    val (silenced, active) = details.alerts.partition { it.isSilenced }
    active.forEach { row(texts = texts, alert = it, state = state, onAlert = reactions.onAlert) }
    if (silenced.isNotEmpty()) {
        section(texts.textOf(R.string.watch_silenced))
        silenced.forEach { row(texts = texts, alert = it, state = state, onAlert = reactions.onAlert) }
    }
    if (details.total > details.alerts.size) {
        text(texts.textOf(R.string.watch_part, details.alerts.size, details.total), TextLook.QUIET)
        openOnPhone(texts, reactions.onPhone)
    }
}

private fun WatchListScope.row(
    texts: WatchTexts,
    alert: WatchAlert,
    state: AlertsState.Shown,
    onAlert: (Fingerprint) -> Unit,
) = button(
    label = alert.nameIn(texts),
    hint =
        texts.textOf(
            R.string.watch_row,
            texts.textOf(alert.severity.title),
            texts.ageOf(alert.startedAt, now = state.now),
        ),
    mark = alert.severity.look,
    key = alert.fingerprint.value,
) { onAlert(alert.fingerprint) }

@Preview(device = WearDevices.LARGE_ROUND)
@Composable
internal fun AlertsScreenPreview() {
    WatchTheme { AlertsScreen(PREVIEW_ALERTS, AlertsReactions()) }
}
