package org.dr460nf1r3.dragoneye.feature.alerts

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState

/** One tick if a refresh changes, adds or removes at least one of the [alerts] that the user can see in the [list]. */
@Composable
internal fun ChangeHaptic(
    alerts: List<Alert>,
    list: LazyListState,
) {
    val states = remember(alerts) { alerts.associate { it.fingerprint.value to it.state } }
    val seenBefore = remember(states) { Snapshot.withoutReadObservation { list.visibleKeys } }
    val known = remember(list) { Known(states) }
    TickOnChange(known, states) { changed ->
        withFrameNanos {}
        changed.any { it in seenBefore || it in list.visibleKeys }
    }
}

/** One tick if a refresh changes the [alert] of the screen, also when it ends or starts again. */
@Composable
internal fun ChangeHaptic(alert: Alert?) {
    val states = alert?.run { mapOf(fingerprint.value to state) }.orEmpty()
    TickOnChange(remember { Known(states) }, states) { true }
}

@Composable
private fun TickOnChange(
    known: Known,
    states: Map<String, AlertState>,
    isVisible: suspend (Set<String>) -> Boolean,
) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(states) {
        val changed = known.update(states)
        if (changed.isNotEmpty() && isVisible(changed)) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }
}

private class Known(
    private var states: Map<String, AlertState>,
) {
    fun update(new: Map<String, AlertState>): Set<String> {
        val changed = (states.keys + new.keys).filterTo(mutableSetOf()) { states[it] != new[it] }
        states = new
        return changed
    }
}

private val LazyListState.visibleKeys: Set<Any>
    get() = layoutInfo.visibleItemsInfo.mapTo(mutableSetOf()) { it.key }
