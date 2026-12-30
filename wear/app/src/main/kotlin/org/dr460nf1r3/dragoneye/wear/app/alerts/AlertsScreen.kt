package org.dr460nf1r3.dragoneye.wear.app.alerts

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.tooling.preview.devices.WearDevices
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.app.action.words
import org.dr460nf1r3.dragoneye.wear.app.look.ClockOnly
import org.dr460nf1r3.dragoneye.wear.app.look.EdgeAction
import org.dr460nf1r3.dragoneye.wear.app.look.WatchList
import org.dr460nf1r3.dragoneye.wear.app.look.WatchListScope
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTexts
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTheme
import org.dr460nf1r3.dragoneye.wear.app.look.hint
import org.dr460nf1r3.dragoneye.wear.app.look.rememberWatchTexts
import org.dr460nf1r3.dragoneye.wear.tile.words

/** The alerts of all profiles. A single profile has no name, because there is nothing to confuse it with. */
@Composable
internal fun AlertsScreen(
    state: AlertsState,
    reactions: AlertsReactions,
) {
    val texts = rememberWatchTexts()
    when (state) {
        AlertsState.Loading -> {
            ClockOnly()
        }

        is AlertsState.Shown -> {
            WatchList(refreshAction(texts, state, reactions.onRefresh).takeIf { state.isRefreshable }) {
                val only = state.groups.singleOrNull()
                if (only == null) {
                    groups(texts, state, reactions)
                } else {
                    alone(texts = texts, shown = state, state = only, reactions = reactions)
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

private fun WatchListScope.alone(
    texts: WatchTexts,
    shown: AlertsState.Shown,
    state: WatchState,
    reactions: AlertsReactions,
) = if (state is WatchState.Known) {
    read(texts = texts, shown = shown, state = state, reactions = reactions)
} else {
    unread(texts, shown, state)
}

private fun WatchListScope.unread(
    texts: WatchTexts,
    shown: AlertsState.Shown,
    state: WatchState,
) = if (shown.isRefreshing) {
    title(texts.textOf(R.string.watch_sending), isAnnounced = true)
} else {
    hint(texts, shown.problem?.words ?: state.words, isAnnounced = true)
}

private fun WatchListScope.read(
    texts: WatchTexts,
    shown: AlertsState.Shown,
    state: WatchState.Known,
    reactions: AlertsReactions,
) {
    val hasActive = state.counts.isNotEmpty()
    if (hasActive) {
        title(texts.textOf(R.string.watch_alerts))
    } else {
        title(texts.textOf(state.words.title), state.words.mark)
    }
    age(texts, shown, state)
    if (hasActive) part(texts, state)
    alerts(texts = texts, state = state, now = shown.now, isInGroup = false, reactions = reactions)
    end(texts, shown.groups, reactions.onPhone)
}

@Preview(device = WearDevices.LARGE_ROUND)
@Composable
internal fun AlertsScreenPreview() {
    WatchTheme { AlertsScreen(PREVIEW_ALERTS, AlertsReactions()) }
}
