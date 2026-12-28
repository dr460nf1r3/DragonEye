package org.dr460nf1r3.dragoneye.wear.app.alerts

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.tooling.preview.devices.WearDevices
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.look
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchContent
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.app.action.PhoneEnd
import org.dr460nf1r3.dragoneye.wear.app.look.EdgeAction
import org.dr460nf1r3.dragoneye.wear.app.look.TextLook
import org.dr460nf1r3.dragoneye.wear.app.look.WatchList
import org.dr460nf1r3.dragoneye.wear.app.look.WatchListScope
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTexts
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTheme
import org.dr460nf1r3.dragoneye.wear.app.look.hint
import org.dr460nf1r3.dragoneye.wear.app.look.openOnPhone
import org.dr460nf1r3.dragoneye.wear.app.look.rememberWatchTexts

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

        is AlertsState.Missing -> {
            WatchList(edge = refreshAction(texts, state.isRefreshing, reactions.onRefresh)) { missing(texts, state) }
        }

        AlertsState.UpdateWatch -> {
            WatchList(edge = null) { hint(texts, PhoneEnd.UPDATE_WATCH) }
        }

        AlertsState.UpdatePhone -> {
            WatchList(edge = null) { hint(texts, PhoneEnd.UPDATE_PHONE) }
        }

        is AlertsState.Shown -> {
            WatchList(edge = refreshAction(texts, state.isRefreshing, reactions.onRefresh)) {
                profile(texts, state, reactions.onProfiles)
                val content = state.content
                if (content == null) {
                    unread(texts, state)
                } else {
                    read(texts = texts, state = state, content = content, reactions = reactions)
                }
            }
        }
    }
}

private fun WatchListScope.missing(
    texts: WatchTexts,
    state: AlertsState.Missing,
) {
    if (state.isRefreshing) {
        title(texts.textOf(R.string.watch_sending))
    } else if (state.problem != null) {
        hint(texts, state.problem)
    } else {
        title(texts.textOf(R.string.watch_no_data), Severity.NEUTRAL)
        text(texts.textOf(R.string.watch_no_data_hint))
    }
}

private fun refreshAction(
    texts: WatchTexts,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
) = EdgeAction(
    label = texts.textOf(if (isRefreshing) R.string.watch_refreshing else R.string.watch_refresh),
    isEnabled = !isRefreshing,
    onClick = onRefresh,
)

private fun WatchListScope.profile(
    texts: WatchTexts,
    state: AlertsState.Shown,
    onProfiles: () -> Unit,
) {
    if (state.profiles.size > 1) {
        val profile = state.nameOf(texts, state.alerts)
        button(profile, hint = texts.textOf(R.string.watch_profiles), onClick = onProfiles)
    }
}

private fun WatchListScope.unread(
    texts: WatchTexts,
    state: AlertsState.Shown,
) {
    val trouble = state.trouble
    if (trouble != null) return hint(texts, trouble)
    title(texts.textOf(R.string.watch_never_read), Severity.NEUTRAL)
    text(texts.textOf(R.string.watch_never_read_hint))
}

private fun WatchListScope.read(
    texts: WatchTexts,
    state: AlertsState.Shown,
    content: WatchContent,
    reactions: AlertsReactions,
) {
    val details = content.details
    val isEmpty = if (details == null) content.counts.isEmpty() else details.alerts.isEmpty()
    if (isEmpty) {
        title(texts.textOf(R.string.watch_empty), Severity.OK.takeIf { state.isCurrent } ?: Severity.NEUTRAL)
    } else {
        title(texts.textOf(R.string.watch_alerts))
    }
    age(texts, state)
    if (details == null) {
        hidden(texts = texts, state = state, content = content, onPhone = reactions.onPhone)
    } else {
        rows(texts = texts, state = state, details = details, reactions = reactions)
    }
}

private fun WatchListScope.hidden(
    texts: WatchTexts,
    state: AlertsState.Shown,
    content: WatchContent,
    onPhone: () -> Unit,
) {
    content.counts.forEach { (severity, count) -> count(texts.textOf(severity.title), count, severity.look) }
    text(texts.textOf(state.whyNoNames), TextLook.QUIET)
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
