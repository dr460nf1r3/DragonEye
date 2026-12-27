package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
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
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedButtonHeight
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.layout.SpreadRow
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.query.R

/** Table or graph, the button that runs the query, and the period of a graph. */
@Composable
internal fun QueryControls(
    query: ConsoleQuery,
    isRunning: Boolean,
    actions: ConsoleActions,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        SpreadRow {
            ConnectedChoice(
                options = ConsoleQuery.Mode.entries,
                chosen = query.mode,
                onChoose = actions.onShowMode,
            ) { mode ->
                stringResource(if (mode == ConsoleQuery.Mode.TABLE) R.string.query_table else R.string.query_graph)
            }
            RunButton(canRun = query.expression.isNotBlank(), isRunning = isRunning, actions = actions)
        }
        if (query.mode == ConsoleQuery.Mode.GRAPH) {
            val period = ConsolePeriod.matching(query.window)
            ConnectedChoice(
                options = ConsolePeriod.entries,
                chosen = period,
                onChoose = { actions.onShowWindow(it.window) },
            ) { stringResource(it.label) }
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
    val height = Modifier.heightIn(min = ConnectedButtonHeight)
    if (isRunning) {
        FilledTonalButton(actions.onStop, height) {
            ButtonContent(icon = R.drawable.console_stop, label = R.string.console_stop)
        }
    } else {
        Button(onClick = actions.onRun, modifier = height, enabled = canRun) {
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
        modifier = Modifier.align(Alignment.CenterVertically).padding(start = MaterialTheme.spacing.iconGap),
    )
}
