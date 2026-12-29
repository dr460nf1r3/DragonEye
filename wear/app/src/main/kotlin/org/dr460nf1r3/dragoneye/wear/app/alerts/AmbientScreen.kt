package org.dr460nf1r3.dragoneye.wear.app.alerts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.compose.foundation.AmbientTickEffect
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.tooling.preview.devices.WearDevices
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTexts
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTheme
import org.dr460nf1r3.dragoneye.wear.app.look.rememberWatchTexts
import org.dr460nf1r3.dragoneye.wear.tile.words

/**
 * What everybody can see on the dimmed display: numbers and no name, in grey and without an area of light. It only
 * calls [stateNow] again when Wear OS wakes the app, which is about one time in a minute.
 */
@Composable
internal fun AmbientScreen(stateNow: () -> AlertsState) {
    var state by remember { mutableStateOf(stateNow()) }
    LocalAmbientModeManager.current?.AmbientTickEffect { state = stateNow() }
    val texts = rememberWatchTexts()
    ScreenScaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            state.summary(texts).forEach { line ->
                Text(
                    text = line,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

private fun AlertsState.summary(texts: WatchTexts): List<String> =
    when (this) {
        AlertsState.Loading -> emptyList()
        is AlertsState.Shown -> summary(texts)
    }

private fun AlertsState.Shown.summary(texts: WatchTexts): List<String> {
    val known = state as? WatchState.Known ?: return listOf(texts.textOf(problem?.title ?: state.words.title))
    val counts =
        known.last.value.counts
            .map { (severity, count) -> texts.countOf(severity, count) }
    val age = if (known is WatchState.Old) R.string.watch_old else R.string.watch_read_at
    return counts.ifEmpty { listOf(texts.textOf(known.words.title)) } +
        texts.textOf(age, texts.timeOf(known.last.readAt, now = now))
}

private fun WatchTexts.countOf(
    severity: AlertSeverity,
    count: Int,
) = textOf(R.string.watch_label, textOf(severity.title), "$count")

@Preview(device = WearDevices.LARGE_ROUND)
@Composable
internal fun AmbientScreenPreview() {
    WatchTheme { AmbientScreen { PREVIEW_ALERTS } }
}
