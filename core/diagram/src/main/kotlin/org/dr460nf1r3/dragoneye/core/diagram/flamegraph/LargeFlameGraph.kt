package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.card.AppearingCard
import org.dr460nf1r3.dragoneye.core.diagram.card.FactCard
import org.dr460nf1r3.dragoneye.core.diagram.card.LoseMissing
import org.dr460nf1r3.dragoneye.core.diagram.card.LostNotice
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
        val state = rememberFlameState()
        val rows = rememberLazyListState()
        val scope = rememberCoroutineScope()
        Column(
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
            modifier = Modifier.fillMaxSize(),
        ) {
            FlameControls(
                isComparison = scene.isComparison,
                isList = isList,
                onListChange = { isList = it },
                state = state,
            )
            if (isList) {
                FunctionList(
                    scene = scene,
                    onOpen = { function ->
                        val call = scene.widestCallOf(function.name)
                        state.open(call)
                        isList = false
                        if (call != null) scope.launch { rows.scrollToItem(call.path.lastIndex) }
                    },
                    modifier = Modifier.weight(1f),
                )
            } else {
                FlameGraph(
                    view = rememberFlameView(scene, state.choice, this@BoxWithConstraints.maxWidth),
                    description = description,
                    state = state,
                    rows = rows,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.FlameGraph(
    view: FlameView?,
    description: String,
    state: FlameState,
    rows: LazyListState,
) {
    if (view == null) {
        CalculatingPanel()
        return
    }
    if (view.choice == state.choice) {
        LoseMissing(state.focus, isFound = view.focus != null)
        LoseMissing(state.selected, isFound = view.selected != null)
    }
    FlameRows(
        view = view,
        colors = state.colors,
        onSelect = state::select,
        state = rows,
        modifier = Modifier.weight(1f).semantics { contentDescription = description },
    )
    listOfNotNull(state.focus.lost, state.selected.lost).distinct().forEach { LostNotice(it) }
    AppearingCard(view.chosen) { call ->
        FactCard(title = call.name, facts = StableList(call.facts)) {
            FilledTonalButton(
                onClick = { state.focus.choose(call.path, call.name) },
                enabled = call.path != view.choice.focus,
            ) { Text(stringResource(R.string.diagram_focus)) }
        }
    }
}

@Composable
private fun FlameControls(
    isComparison: Boolean,
    isList: Boolean,
    onListChange: (Boolean) -> Unit,
    state: FlameState,
) {
    ChipRow(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        ConnectedChoice(options = listOf(true, false), chosen = isList, onChoose = onListChange) {
            stringResource(if (it) R.string.diagram_functions else R.string.diagram_flames)
        }
        if (!isList) GraphControls(state, isComparison)
    }
}

@Composable
private fun GraphControls(
    state: FlameState,
    isComparison: Boolean,
) {
    if (!isComparison) {
        ConnectedChoice(options = FlameColors.entries, chosen = state.colors, onChoose = { state.colors = it }) {
            stringResource(it.label)
        }
    }
    if (state.focus.identity.isNotEmpty()) {
        OutlinedButton(onClick = { state.focus.clear() }) { Text(stringResource(R.string.diagram_reset)) }
    }
}

private val FlameColors.label: Int
    get() =
        when (this) {
            FlameColors.PACKAGE -> R.string.diagram_by_package
            FlameColors.VALUE -> R.string.diagram_by_value
        }
