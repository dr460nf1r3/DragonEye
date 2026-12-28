package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Moves the plane of the [state]. All ways to operate a plane end here, and a new one stops the movement before it. */
@Stable
internal class PlaneControl(
    private val state: PlaneState,
    private val scope: CoroutineScope,
    private val spec: FiniteAnimationSpec<PlaneView>,
) {
    private var movement: Job? = null

    fun stop() {
        movement?.cancel()
        state.rest()
    }

    fun transform(
        focus: Offset,
        distance: Offset,
        zoom: Float,
    ) {
        stop()
        state.transform(focus = focus, distance = distance, zoom = zoom)
    }

    fun fling(velocity: Velocity) {
        move { state.fling(velocity, spec) }
    }

    fun zoomIn(focus: Offset) {
        move { state.zoomIn(focus, spec) }
    }

    fun visit(area: PlaneArea) {
        move { state.visit(area, spec) }
    }

    fun perform(command: PlaneCommand) {
        move { state.perform(command, spec) }
    }

    private fun move(movement: suspend () -> Unit) {
        this.movement?.cancel()
        this.movement = scope.launch { movement() }
    }
}

@Composable
internal fun rememberPlaneControl(state: PlaneState): PlaneControl {
    val scope = rememberCoroutineScope()
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<PlaneView>()
    return remember(state, scope, spec) { PlaneControl(state, scope, spec) }
}
