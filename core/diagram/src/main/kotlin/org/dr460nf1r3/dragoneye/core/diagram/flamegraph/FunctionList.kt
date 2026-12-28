package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.card.FactLines
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.layout.SearchField
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** The functions of a profile with their costs. Each name is complete, which it is not in a narrow bar. */
@Composable
internal fun FunctionList(
    scene: FlameScene,
    onOpen: (FunctionCost) -> Unit,
    modifier: Modifier = Modifier,
) {
    val search = rememberTextFieldState()
    val orders = FunctionOrder.entries - if (scene.isComparison) FunctionOrder.OWN else FunctionOrder.CHANGE
    var order by rememberSaveable { mutableStateOf(orders.first()) }
    val view = rememberFunctionView(scene, order, search)
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        SearchField(search, stringResource(R.string.diagram_search_functions))
        ChipRow {
            Text(stringResource(R.string.diagram_sort), style = MaterialTheme.typography.labelLarge)
            ConnectedChoice(options = orders, chosen = order, onChoose = { order = it }) { stringResource(it.label) }
        }
        when {
            view == null -> {
                CalculatingPanel()
            }

            view.functions.isEmpty() -> {
                PanelMessage(stringResource(R.string.diagram_no_function))
            }

            else -> {
                LazyColumn {
                    items(view.functions, key = FunctionCost::name) { function ->
                        FunctionRow(function, view.texts, onOpen = { onOpen(function) })
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

private val FunctionOrder.label: Int
    get() =
        when (this) {
            FunctionOrder.OWN -> R.string.diagram_own
            FunctionOrder.TOTAL -> R.string.diagram_total
            FunctionOrder.CHANGE -> R.string.diagram_change
            FunctionOrder.NAME -> R.string.diagram_name
        }

@Composable
private fun FunctionRow(
    function: FunctionCost,
    texts: CostTexts,
    onOpen: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap),
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(vertical = MaterialTheme.spacing.itemGap),
    ) {
        Text(function.name, style = MaterialTheme.typography.titleSmall)
        FactLines(note = "", facts = StableList(texts.factsOf(function)))
    }
}
