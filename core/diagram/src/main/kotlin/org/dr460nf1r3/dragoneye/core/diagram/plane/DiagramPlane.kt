package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.flow.filterNot
import org.dr460nf1r3.dragoneye.core.chart.panel.LocalPanelFailure
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.diagram.DIAGRAM_THREADS

/** Draws the part of the [scene] that the [state] chose. It has no gestures of its own. */
@Composable
internal fun DiagramPlane(
    scene: DiagramScene,
    state: PlaneState,
    modifier: Modifier = Modifier,
    selected: String? = null,
    threads: CalculationThreads = DIAGRAM_THREADS,
) {
    val pen = rememberPlanePen()
    if (scene.hasImages) CalculatedImages(scene = scene, state = state, pen = pen, threads = threads)
    Canvas(modifier.clipToBounds().onSizeChanged { state.size = it.toSize() }) {
        if (!state.size.isEmpty()) with(scene) { draw(state.place, selected, pen) }
    }
}

/** The state knows its [scene] before a plane is on the screen, because a list can move it too. */
@Composable
internal fun rememberPlaneState(scene: DiagramScene): PlaneState {
    val density = LocalDensity.current
    return rememberSaveable(saver = PlaneState.Saver) { PlaneState() }.apply { show(scene, density) }
}

// A pan is faster than the images. The places that it passed in the meantime get none.
@Composable
private fun CalculatedImages(
    scene: DiagramScene,
    state: PlaneState,
    pen: PlanePen,
    threads: CalculationThreads,
) {
    val failure = LocalPanelFailure.current
    LaunchedEffect(scene, state, pen to threads) {
        snapshotFlow { state.place }
            .filterNot { it.window.size.isEmpty() }
            .collect { place ->
                pen.images =
                    failure.guarded(pen.images) { threads.stoppable { scene.imagesAt(place, pen.colors) } }
            }
    }
}
