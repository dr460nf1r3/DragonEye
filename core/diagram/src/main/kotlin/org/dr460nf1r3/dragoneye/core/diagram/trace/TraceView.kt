package org.dr460nf1r3.dragoneye.core.diagram.trace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList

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
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): TraceView {
    val view by produceState(
        initialValue = TraceView(scene, scene.trace.rows),
        key1 = scene,
        key2 = closed,
        key3 = search,
    ) {
        value = withContext(dispatcher) { TraceView(scene, scene.trace.shown(closed.toSet(), search)) }
    }
    return view
}
