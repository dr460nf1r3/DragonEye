package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** The choices of the user. They are paths of names, so they stay after a refresh of the data. */
@Stable
internal class FlameState(
    val scene: FlameScene,
    colors: MutableState<FlameColors>,
    focus: MutableState<List<String>>,
    selected: MutableState<List<String>>,
) {
    private var colors by colors
    private var focusPath by focus
    private var selectedPath by selected

    // A profile can have many calls, so this is only for a change of a path.
    private val focus by derivedStateOf { scene.profile.find(focusPath) }
    private val selected by derivedStateOf { scene.profile.find(selectedPath) }

    val look: FlameLook get() = FlameLook(colors = colors, focus = focus, selected = selected)

    fun paint(colors: FlameColors) {
        this.colors = colors
    }

    fun select(call: Int?) {
        selectedPath = pathOf(call)
    }

    fun focus(call: Int?) {
        focusPath = pathOf(call)
    }

    /** Shows a [call] that is perhaps not a part of the focus. */
    fun open(call: Int?) {
        focus(null)
        select(call)
    }

    private fun pathOf(call: Int?) = call?.let(scene.profile::pathOf).orEmpty()
}

@Composable
internal fun rememberFlameState(scene: FlameScene): FlameState {
    val colors = rememberSaveable { mutableStateOf(FlameColors.PACKAGE) }
    val focus = rememberSaveable { mutableStateOf(emptyList<String>()) }
    val selected = rememberSaveable { mutableStateOf(emptyList<String>()) }
    return remember(scene) { FlameState(scene = scene, colors = colors, focus = focus, selected = selected) }
}
