package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.toSize

/** Draws the part of the [scene] that the [state] chose. It has no gestures of its own. */
@Composable
internal fun DiagramPlane(
    scene: DiagramScene,
    state: PlaneState,
    modifier: Modifier = Modifier,
    selected: String? = null,
) {
    val density = LocalDensity.current
    state.show(scene, density)
    val pen = rememberPlanePen()
    Canvas(modifier.clipToBounds().onSizeChanged { state.size = it.toSize() }) {
        if (!state.size.isEmpty()) with(scene) { draw(state.place, selected, pen) }
    }
}

@Composable
internal fun rememberPlaneState(): PlaneState = rememberSaveable(saver = PlaneState.Saver) { PlaneState() }
