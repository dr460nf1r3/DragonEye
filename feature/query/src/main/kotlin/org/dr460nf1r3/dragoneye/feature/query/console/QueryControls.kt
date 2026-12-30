package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.queryview.PeriodButton
import org.dr460nf1r3.dragoneye.core.queryview.RunButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.query.R
import java.time.ZoneId

private const val NOW = "now"

/**
 * Table or graph, the button that runs the query, and the period. A PromQL table of this moment does not need one, but
 * `$__auto` is the whole period in a LogQL table.
 */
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
            ) { mode -> stringResource(mode.label) }
            RunButton(
                canRun = query.expression.isNotBlank(),
                isRunning = isRunning,
                onRun = actions.onRun,
                onStop = actions.onStop,
            )
        }
        val isOfThisMoment = query.mode == ConsoleQuery.Mode.TABLE && query.window.to == NOW
        if (!isOfThisMoment || query.language == QueryLanguage.LOGQL) {
            PeriodButton(window = query.window, period = period, zone = zone, onChoose = actions.onShowWindow)
        }
    }
}

@get:StringRes
internal val ConsoleQuery.Mode.label: Int
    get() =
        when (this) {
            ConsoleQuery.Mode.TABLE -> R.string.query_table
            ConsoleQuery.Mode.GRAPH -> R.string.query_graph
        }
