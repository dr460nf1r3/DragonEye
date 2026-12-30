package org.dr460nf1r3.dragoneye.wear.app.alerts

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.tooling.preview.devices.WearDevices
import org.dr460nf1r3.dragoneye.core.look.look
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.core.wear.find
import org.dr460nf1r3.dragoneye.core.wear.stateWithout
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.app.look.ClockOnly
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
import java.time.Instant

@Composable
internal fun AlertScreen(
    shown: AlertsState,
    target: PhoneTarget,
    isUnsure: Boolean,
    reactions: AlertsReactions,
) {
    when (shown) {
        AlertsState.Loading -> {
            ClockOnly()
        }

        is AlertsState.Shown -> {
            val texts = rememberWatchTexts()
            val alert = shown.data.find(target)
            if (alert == null) {
                WatchList(edge = null) {
                    hint(texts, shown.data.stateWithout(target, shown.now).words, isAnnounced = true)
                    openOnPhone(texts) { reactions.onPhone(target) }
                }
            } else {
                val old = shown.groups.filterIsInstance<WatchState.Old>().find { it.alerts.profile == target.profile }
                KnownAlert(
                    alert = alert,
                    now = shown.now,
                    isUnsure = isUnsure,
                    onAct = reactions.onAct,
                    onPhone = { reactions.onPhone(target) },
                ) { old?.let { age(texts, shown, it) } }
            }
        }
    }
}

@Composable
private fun KnownAlert(
    alert: WatchAlert,
    now: Instant,
    isUnsure: Boolean,
    onAct: (NotificationAction) -> Unit,
    onPhone: () -> Unit,
    age: WatchListScope.() -> Unit,
) {
    val texts = rememberWatchTexts()
    val isOpen = !alert.isSilenced && !isUnsure
    val acknowledge =
        EdgeAction(texts.textOf(R.string.watch_acknowledge)) { onAct(NotificationAction.ACKNOWLEDGE) }
    WatchList(edge = acknowledge.takeIf { isOpen }) {
        facts(texts, alert, now)
        age()
        if (isUnsure) text(texts.textOf(R.string.watch_wait), TextLook.ALARM)
        if (isOpen) {
            button(texts.textOf(R.string.watch_silence)) { onAct(NotificationAction.SILENCE_ONE_HOUR) }
        }
        openOnPhone(texts, onPhone)
    }
}

private fun WatchListScope.facts(
    texts: WatchTexts,
    alert: WatchAlert,
    now: Instant,
) {
    title(alert.nameIn(texts), alert.severity.look)
    text(texts.textOf(alert.severity.title), TextLook.QUIET)
    text(texts.textOf(R.string.watch_since, texts.timeOf(alert.startedAt, now = now)), TextLook.QUIET)
    if (alert.isSilenced) text(texts.textOf(R.string.watch_silenced))
    alert.summary?.let { text(it) }
    alert.labels.forEach { (name, value) ->
        text(texts.textOf(R.string.watch_label, name, value), TextLook.QUIET)
    }
}

@Preview(device = WearDevices.LARGE_ROUND)
@Composable
internal fun AlertScreenPreview() {
    WatchTheme {
        AlertScreen(
            shown = PREVIEW_ALERTS,
            target = PREVIEW_TARGET,
            isUnsure = false,
            reactions = AlertsReactions(),
        )
    }
}
