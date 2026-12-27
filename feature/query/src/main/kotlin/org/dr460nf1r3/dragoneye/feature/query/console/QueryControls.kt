package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.feature.query.R

/** Table or graph, the button that runs the query, and the period of a graph. */
@Composable
internal fun QueryControls(
    query: ConsoleQuery,
    isRunning: Boolean,
    actions: ConsoleActions,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        FlowRow(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            ConnectedChoice(
                options = ConsoleQuery.Mode.entries,
                chosen = query.mode,
                label = { if (it == ConsoleQuery.Mode.TABLE) R.string.console_table else R.string.console_graph },
                onChoose = actions.onShowMode,
            )
            RunButton(canRun = query.expression.isNotBlank(), isRunning = isRunning, actions = actions)
        }
        if (query.mode == ConsoleQuery.Mode.GRAPH) {
            val period = ConsolePeriod.matching(query.window)
            ConnectedChoice(
                options = ConsolePeriod.entries,
                chosen = period,
                label = { it.label },
                onChoose = { actions.onShowWindow(it.window) },
            )
            if (period == null) {
                Text(
                    text = stringResource(R.string.console_linked_period, query.window.from, query.window.to),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RunButton(
    canRun: Boolean,
    isRunning: Boolean,
    actions: ConsoleActions,
) {
    if (isRunning) {
        FilledTonalButton(actions.onStop) {
            ButtonContent(icon = R.drawable.console_stop, label = R.string.console_stop)
        }
    } else {
        Button(onClick = actions.onRun, enabled = canRun) {
            ButtonContent(icon = R.drawable.console_run, label = R.string.console_run)
        }
    }
}

@Composable
private fun RowScope.ButtonContent(
    icon: Int,
    label: Int,
) {
    Icon(painterResource(icon), contentDescription = null)
    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.labelLargeEmphasized,
        modifier = Modifier.align(Alignment.CenterVertically).padding(start = 8.dp),
    )
}
