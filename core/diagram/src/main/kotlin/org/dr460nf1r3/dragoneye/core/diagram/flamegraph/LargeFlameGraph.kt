package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.card.AppearingCard
import org.dr460nf1r3.dragoneye.core.diagram.card.FactCard
import org.dr460nf1r3.dragoneye.core.diagram.card.rememberIsScreenRead
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.theme.WindowWidth
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** A profile on a whole screen: its functions as a list, or its calls as a graph. */
@Composable
internal fun LargeFlameGraph(
    scene: FlameScene,
    description: String,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val isPhone = maxWidth < WindowWidth.Medium && !scene.isGraphOnly
        val isListFirst = rememberIsScreenRead() || isPhone
        var isList by rememberSaveable { mutableStateOf(isListFirst) }
        val state = rememberFlameState(scene)
        val rows = rememberLazyListState()
        val scope = rememberCoroutineScope()
        Column(
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
            modifier = Modifier.fillMaxSize(),
        ) {
            FlameControls(isList = isList, onListChange = { isList = it }, state = state)
            if (isList) {
                FunctionList(
                    scene = scene,
                    onOpen = { function ->
                        val call = scene.widestCallOf(function.name)
                        state.open(call)
                        isList = false
                        if (call != null) scope.launch { rows.scrollToItem(scene.profile.levels[call]) }
                    },
                    modifier = Modifier.weight(1f),
                )
            } else {
                FlameRows(
                    scene = scene,
                    look = state.look,
                    onSelect = state::select,
                    state = rows,
                    modifier = Modifier.weight(1f).semantics { contentDescription = description },
                )
                AppearingCard(state.look.selected) { call -> CallCard(scene, call, state) }
            }
        }
    }
}

@Composable
private fun FlameControls(
    isList: Boolean,
    onListChange: (Boolean) -> Unit,
    state: FlameState,
) {
    ChipRow(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        ConnectedChoice(options = listOf(true, false), chosen = isList, onChoose = onListChange) {
            stringResource(if (it) R.string.diagram_functions else R.string.diagram_flames)
        }
        if (!isList) GraphControls(state)
    }
}

@Composable
private fun GraphControls(state: FlameState) {
    if (!state.scene.isComparison) {
        ConnectedChoice(options = FlameColors.entries, chosen = state.look.colors, onChoose = state::paint) {
            stringResource(it.label)
        }
    }
    if (state.look.focus != null) {
        TextButton(onClick = { state.focus(null) }) { Text(stringResource(R.string.diagram_reset)) }
    }
}

private val FlameColors.label: Int
    get() =
        when (this) {
            FlameColors.PACKAGE -> R.string.diagram_by_package
            FlameColors.VALUE -> R.string.diagram_by_value
        }

@Composable
private fun CallCard(
    scene: FlameScene,
    call: Int,
    state: FlameState,
) {
    val cost = remember(scene, call) { scene.costOf(call) }
    FactCard(title = cost.name, facts = StableList(scene.texts.factsOf(cost))) {
        FilledTonalButton(onClick = { state.focus(call) }, enabled = call != state.look.focus) {
            Text(stringResource(R.string.diagram_focus))
        }
    }
}
