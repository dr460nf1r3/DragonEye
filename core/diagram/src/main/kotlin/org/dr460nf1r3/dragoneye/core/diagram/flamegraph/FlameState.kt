package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import org.dr460nf1r3.dragoneye.core.diagram.card.Selection
import org.dr460nf1r3.dragoneye.core.diagram.card.rememberSelection

/** The choices of the user. A call is a path of names here, so it stays after a refresh of the data. */
@Stable
internal class FlameState(
    colors: MutableState<FlameColors>,
    val focus: Selection,
    val selected: Selection,
) {
    var colors by colors

    val choice: FlameChoice get() = FlameChoice(focus = focus.identity, selected = selected.identity)

    fun select(call: ChosenCall?) {
        focus.forget()
        if (call == null) selected.clear() else selected.choose(call.path, call.name)
    }

    /** Shows a [call] that is perhaps not a part of the focus. */
    fun open(call: ChosenCall?) {
        focus.clear()
        select(call)
    }
}

@Composable
internal fun rememberFlameState(): FlameState {
    val colors = rememberSaveable { mutableStateOf(FlameColors.PACKAGE) }
    val focus = rememberSelection()
    val selected = rememberSelection()
    return remember { FlameState(colors = colors, focus = focus, selected = selected) }
}
