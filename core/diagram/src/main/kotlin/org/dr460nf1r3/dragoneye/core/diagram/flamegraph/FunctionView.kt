package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest
import org.dr460nf1r3.dragoneye.core.chart.panel.LocalPanelFailure
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.diagram.DIAGRAM_THREADS

/** The visible [functions] with the texts of the scene that they belong to. */
@Immutable
internal data class FunctionView(
    val texts: CostTexts,
    val functions: List<FunctionCost>,
)

/** Null until the first list is ready. After that, the last one stays while the next one is not ready. */
@Composable
internal fun rememberFunctionView(
    scene: FlameScene,
    order: FunctionOrder,
    search: TextFieldState,
    threads: CalculationThreads = DIAGRAM_THREADS,
): FunctionView? {
    val failure = LocalPanelFailure.current
    val view by produceState<FunctionView?>(initialValue = null, key1 = scene, key2 = order) {
        snapshotFlow { search.text.toString() }.collectLatest { text ->
            value =
                failure.guarded(value) {
                    threads.stoppable {
                        FunctionView(scene.texts, scene.functions.shown(order, text, scene.texts::changeOf))
                    }
                }
        }
    }
    return view
}
