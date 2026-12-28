package org.dr460nf1r3.dragoneye.core.diagram.trace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import org.dr460nf1r3.dragoneye.core.chart.panel.LocalPanelFailure
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.diagram.DIAGRAM_THREADS

/** The visible [rows] of the trace of one [scene]. They are only valid together with it. */
@Immutable
internal data class TraceView(
    val scene: TraceScene,
    val rows: List<TraceRow>,
)

/** The last view stays while the next one is not ready. */
@Composable
internal fun rememberTraceView(
    scene: TraceScene,
    closed: StableList<String>,
    search: String,
    threads: CalculationThreads = DIAGRAM_THREADS,
): TraceView {
    val failure = LocalPanelFailure.current
    val view by produceState(
        initialValue = TraceView(scene, scene.trace.rows),
        key1 = scene,
        key2 = closed,
        key3 = search,
    ) {
        value =
            failure.guarded(value) {
                threads.stoppable { TraceView(scene, scene.trace.shown(closed.toSet(), search)) }
            }
    }
    return view
}
