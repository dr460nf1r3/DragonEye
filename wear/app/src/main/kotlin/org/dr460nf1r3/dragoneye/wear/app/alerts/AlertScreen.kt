package org.dr460nf1r3.dragoneye.wear.app.alerts

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.tooling.preview.devices.WearDevices
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.look
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.app.look.EdgeAction
import org.dr460nf1r3.dragoneye.wear.app.look.TextLook
import org.dr460nf1r3.dragoneye.wear.app.look.WatchList
import org.dr460nf1r3.dragoneye.wear.app.look.WatchListScope
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTexts
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTheme
import org.dr460nf1r3.dragoneye.wear.app.look.hint
import org.dr460nf1r3.dragoneye.wear.app.look.openOnPhone
import org.dr460nf1r3.dragoneye.wear.app.look.rememberWatchTexts

/** The [alert] is null if the watch does not have it now. */
@Composable
internal fun AlertScreen(
    state: AlertsState,
    alert: WatchAlert?,
    isUnsure: Boolean,
    reactions: AlertsReactions,
) {
    val texts = rememberWatchTexts()
    if (alert == null || state !is AlertsState.Shown) {
        WatchList(edge = null) { missing(texts, state, reactions.onPhone) }
        return
    }
    val isOpen = !alert.isSilenced && !isUnsure
    val acknowledge =
        EdgeAction(texts.textOf(R.string.watch_acknowledge)) { reactions.onAct(NotificationAction.ACKNOWLEDGE) }
    WatchList(edge = acknowledge.takeIf { isOpen }) {
        facts(texts, alert, state)
        if (isUnsure) text(texts.textOf(R.string.watch_wait), TextLook.ALARM)
        if (isOpen) {
            button(texts.textOf(R.string.watch_silence)) { reactions.onAct(NotificationAction.SILENCE_ONE_HOUR) }
        }
        openOnPhone(texts, reactions.onPhone)
    }
}

private fun WatchListScope.missing(
    texts: WatchTexts,
    state: AlertsState,
    onPhone: () -> Unit,
) {
    val shown = state as? AlertsState.Shown
    val trouble = shown?.takeIf { it.content == null }?.trouble
    val nameless = shown?.takeIf { it.content?.details == null }
    if (trouble != null) {
        hint(texts, trouble)
    } else if (nameless != null) {
        val isLocked = nameless.alerts.isAppLocked == true
        title(texts.textOf(if (isLocked) R.string.watch_hidden else R.string.watch_names_missing), Severity.NEUTRAL)
        text(texts.textOf(nameless.whyNoNames))
    } else {
        title(texts.textOf(R.string.watch_gone), Severity.NEUTRAL)
        text(texts.textOf(R.string.watch_gone_hint))
    }
    openOnPhone(texts, onPhone)
}

private fun WatchListScope.facts(
    texts: WatchTexts,
    alert: WatchAlert,
    state: AlertsState.Shown,
) {
    title(alert.nameIn(texts), alert.severity.look)
    text(texts.textOf(alert.severity.title), TextLook.QUIET)
    text(texts.textOf(R.string.watch_since, texts.timeOf(alert.startedAt, now = state.now)), TextLook.QUIET)
    if (alert.isSilenced) text(texts.textOf(R.string.watch_silenced))
    alert.summary?.let { text(it) }
    alert.labels.forEach { (name, value) ->
        text(texts.textOf(R.string.watch_label, name, value), TextLook.QUIET)
    }
    if (!state.isCurrent) age(texts, state)
}

@Preview(device = WearDevices.LARGE_ROUND)
@Composable
internal fun AlertScreenPreview() {
    WatchTheme {
        AlertScreen(
            state = PREVIEW_ALERTS,
            alert = PREVIEW_ALERT,
            isUnsure = false,
            reactions = AlertsReactions(),
        )
    }
}
