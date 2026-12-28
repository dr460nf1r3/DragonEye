package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/** One tick if a refresh takes at least one of the [values] over a threshold while the panel is visible. */
@Composable
internal fun Modifier.feltChanges(values: StableList<ReducedValue>): Modifier {
    val haptics = LocalHapticFeedback.current
    val changes = remember(haptics) { ThresholdHaptic(haptics) }
    val severities = values.associate { it.name to it.severity }
    SideEffect(changes, severities) { changes.update(severities) }
    return onVisibilityChanged { changes.isVisible = it }
}

private class ThresholdHaptic(
    private val haptics: HapticFeedback,
) {
    private var known = emptyMap<String, Severity?>()
    var isVisible = false

    // A value that is missing for a while keeps its last severity here.
    fun update(severities: Map<String, Severity?>) {
        val hasChange = severities.any { (name, severity) -> name in known && known[name] != severity }
        if (hasChange && isVisible) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        known = known + severities
    }
}
