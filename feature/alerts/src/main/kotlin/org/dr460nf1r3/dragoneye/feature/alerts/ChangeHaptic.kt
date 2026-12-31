package org.dr460nf1r3.dragoneye.feature.alerts

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.list.AlertListState

/** One tick if a refresh changes, adds or removes at least one of the alerts that the user can see in the [list]. */
@Composable
internal fun ChangeHaptic(
    state: AlertListState.Content,
    list: LazyListState,
) {
    TickOnChange(remember(state.loaded.map { it.alerts }) { AlertStates(state.loaded) }, list)
}

/** One tick if a refresh changes the [alert] of the screen, also when it ends or starts again. */
@Composable
internal fun ChangeHaptic(
    alert: Alert?,
    loaded: AlertFeed.State.Loaded,
) {
    TickOnChange(AlertStates(listOf(loaded.copy(alerts = listOfNotNull(alert)))), list = null)
}

@Composable
private fun TickOnChange(
    states: AlertStates,
    list: LazyListState?,
) {
    val haptics = LocalHapticFeedback.current
    var known by remember(list) { mutableStateOf(states) }
    val seenBefore = remember(states) { Snapshot.withoutReadObservation { list?.visibleKeys.orEmpty() } }
    LaunchedEffect(states) {
        val changed = states.changesFrom(known)
        known = states
        if (changed.isNotEmpty() && (list == null || list.shows(changed, seenBefore))) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
    }
}

private suspend fun LazyListState.shows(
    changed: Set<String>,
    seenBefore: Set<Any>,
): Boolean {
    withFrameNanos {}
    return changed.any { it in seenBefore || it in visibleKeys }
}

private val LazyListState.visibleKeys: Set<Any>
    get() = layoutInfo.visibleItemsInfo.mapTo(mutableSetOf()) { it.key }
