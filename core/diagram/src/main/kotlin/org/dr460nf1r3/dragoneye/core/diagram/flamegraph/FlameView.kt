package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.panel.LocalPanelFailure
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.diagram.DIAGRAM_THREADS

private val NARROWEST_BAR = 1.dp

/**
 * All that a flame graph shows at one moment. The [rows], the [focus] and the [selected] call are numbers of calls of
 * the [scene], so they are only valid together with it.
 */
@Immutable
internal data class FlameView(
    val scene: FlameScene,
    val choice: FlameChoice,
    val focus: Int?,
    val selected: Int?,
    val width: Float,
    val rows: List<List<FlameBar>>,
) {
    val chosen: ChosenCall? = selected?.let(scene::chosen)
}

/** A new selection keeps the bars of the [last] view. */
internal fun FlameScene.viewOf(
    choice: FlameChoice,
    width: Float,
    least: Float,
    last: FlameView?,
): FlameView {
    val focus = profile.find(choice.focus)
    val isSame = last != null && last.scene === this && last.focus == focus && last.width == width
    return FlameView(
        scene = this,
        choice = choice,
        focus = focus,
        selected = profile.find(choice.selected),
        width = width,
        rows = if (isSame) last.rows else profile.bars(focus = focus, width = width, least = least),
    )
}

/** The last view stays while the next one is not ready. It is null before the first one. */
@Composable
internal fun rememberFlameView(
    scene: FlameScene,
    choice: FlameChoice,
    width: Dp,
    threads: CalculationThreads = DIAGRAM_THREADS,
): FlameView? {
    val density = LocalDensity.current
    val size = with(density) { width.toPx() to NARROWEST_BAR.toPx() }
    val failure = LocalPanelFailure.current
    val view by produceState<FlameView?>(initialValue = null, key1 = scene, key2 = choice, key3 = size) {
        val last = value
        value =
            failure.guarded(last) {
                threads.stoppable {
                    scene.viewOf(choice = choice, width = size.first, least = size.second, last = last)
                }
            }
    }
    return view
}
