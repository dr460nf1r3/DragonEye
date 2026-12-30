package org.dr460nf1r3.dragoneye.wear.app.alerts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.compose.foundation.AmbientTickEffect
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.tooling.preview.devices.WearDevices
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.wear.WatchOverview
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.core.wear.overviewAt
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.app.look.DimmedFrame
import org.dr460nf1r3.dragoneye.wear.app.look.DimmedLine
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTexts
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTheme
import org.dr460nf1r3.dragoneye.wear.app.look.rememberWatchTexts
import org.dr460nf1r3.dragoneye.wear.tile.words

/**
 * What everybody can see on the dimmed display: the numbers of all profiles together and no name. It only calls
 * [stateNow] again when Wear OS wakes the app, which is about one time in a minute.
 */
@Composable
internal fun AmbientScreen(stateNow: () -> AlertsState) {
    var state by remember { mutableStateOf(stateNow()) }
    LocalAmbientModeManager.current?.AmbientTickEffect { state = stateNow() }
    val texts = rememberWatchTexts()
    DimmedFrame { state.summary(texts).forEach { DimmedLine(it) } }
}

private fun AlertsState.summary(texts: WatchTexts): List<String> =
    when (this) {
        AlertsState.Loading -> emptyList()
        is AlertsState.Shown -> summary(texts)
    }

private fun AlertsState.Shown.summary(texts: WatchTexts): List<String> {
    val overview = data.overviewAt(now)
    val readAt = overview.readAt ?: return listOf(texts.textOf(problem?.title ?: overview.state.words.title))
    val age = if (overview.hasOldTime) R.string.watch_old else R.string.watch_read_at
    return overview.linesIn(texts) + texts.textOf(age, texts.timeOf(readAt, now = now))
}

private fun WatchOverview.linesIn(texts: WatchTexts): List<String> {
    val numbers =
        counts.map { (severity, count) -> texts.textOf(R.string.watch_label, texts.textOf(severity.title), "$count") }
    val reason = if (numbers.isEmpty()) state else doubt.takeUnless { isOld && it is WatchState.Old }
    return numbers + listOfNotNull(reason).map { texts.textOf(it.words.title) }
}

// Without a count, the time is the one of the oldest answer.
private val WatchOverview.hasOldTime: Boolean
    get() = if (counts.isEmpty()) states.any { it is WatchState.Old } else isOld

@Preview(device = WearDevices.LARGE_ROUND)
@Composable
internal fun AmbientScreenPreview() {
    WatchTheme { AmbientScreen { PREVIEW_ALERTS } }
}
