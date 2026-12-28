package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Booleans
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Texts
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Times
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.queryview.OldResultNotice
import org.dr460nf1r3.dragoneye.core.queryview.RunError
import org.dr460nf1r3.dragoneye.core.queryview.RunProgress
import org.dr460nf1r3.dragoneye.core.ui.state.DataAge
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.query.R
import java.time.ZoneId

/** The result of the last run. The [query] of the editor tells if the result is from another one. */
@Composable
internal fun ResultPane(
    result: ConsoleResult,
    query: ConsoleQuery,
    zone: ZoneId,
    actions: ConsoleActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.onSizeChanged { actions.onMeasure(it.width) }) {
        when {
            result.answer != null -> {
                AnswerContent(
                    answer = result.answer,
                    isRunning = result.isRunning,
                    problem = result.problem,
                    query = query,
                    zone = zone,
                    actions = actions,
                )
            }

            result.isRunning -> {
                LoadingState()
            }

            result.problem != null -> {
                RunError(
                    error = result.problem,
                    onRun = actions.onRun,
                    onSignIn = actions.links.common.onSignIn,
                )
            }

            else -> {
                EmptyState(
                    title = stringResource(R.string.console_empty),
                    explanation = stringResource(R.string.console_empty_hint),
                )
            }
        }
    }
}

@Composable
private fun AnswerContent(
    answer: ConsoleResult.Answer,
    isRunning: Boolean,
    problem: StackError?,
    query: ConsoleQuery,
    zone: ZoneId,
    actions: ConsoleActions,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (isRunning) RunProgress()
        if (problem != null) {
            OldResultNotice(
                problem = problem,
                oldQuery = answer.query.expression.takeIf { it != query.expression },
                onRun = actions.onRun,
                onSignIn = actions.links.common.onSignIn,
            )
        }
        DataAge(
            time = DataTime(answer.readAt, isOutdated = problem != null),
            style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
        )
        if (answer.data.isEmpty) {
            EmptyState(
                title = stringResource(R.string.console_no_result),
                explanation = stringResource(R.string.console_no_result_hint),
            )
        } else {
            PanelChart(
                panel = answer.panel,
                data = answer.data,
                range = answer.range,
                zone = zone,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private val PanelData.isEmpty: Boolean
    get() =
        errors.isEmpty() &&
            frames.all { frame ->
                frame.fields.all { field ->
                    when (val column = field.column) {
                        is Times -> column.epochMilliseconds.isEmpty()
                        is Numbers -> column.values.isEmpty()
                        is Texts -> column.values.isEmpty()
                        is Booleans -> column.values.isEmpty()
                    }
                }
            }
