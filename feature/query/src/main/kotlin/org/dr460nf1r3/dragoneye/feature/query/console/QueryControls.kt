package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.time.TimeButton
import org.dr460nf1r3.dragoneye.core.chart.time.TimeSheet
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedButtonHeight
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.query.R
import java.time.ZoneId

private const val NOW = "now"

/** Table or graph, the button that runs the query, and the period. A table of this moment does not need one. */
@Composable
internal fun QueryControls(
    query: ConsoleQuery,
    period: TimeRange,
    zone: ZoneId,
    isRunning: Boolean,
    actions: ConsoleActions,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        ChipRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ConnectedChoice(
                options = ConsoleQuery.Mode.entries,
                chosen = query.mode,
                onChoose = actions.onShowMode,
            ) { mode ->
                stringResource(if (mode == ConsoleQuery.Mode.TABLE) R.string.query_table else R.string.query_graph)
            }
            RunButton(canRun = query.expression.isNotBlank(), isRunning = isRunning, actions = actions)
        }
        if (query.mode == ConsoleQuery.Mode.GRAPH || query.window.to != NOW) {
            PeriodButton(window = query.window, period = period, zone = zone, onChoose = actions.onShowWindow)
        }
    }
}

@Composable
private fun PeriodButton(
    window: TimeWindow,
    period: TimeRange,
    zone: ZoneId,
    onChoose: (TimeWindow) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    TimeButton(
        window = window,
        zone = zone,
        onClick = { isOpen = true },
        colors = ButtonDefaults.filledTonalButtonColors(),
    )
    if (isOpen) {
        TimeSheet(
            window = window,
            period = period,
            zone = zone,
            onChoose = { chosen ->
                isOpen = false
                onChoose(chosen)
            },
            onDismiss = { isOpen = false },
        )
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
