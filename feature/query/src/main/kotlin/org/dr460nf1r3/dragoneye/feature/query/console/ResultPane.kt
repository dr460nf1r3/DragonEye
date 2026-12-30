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
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.queryview.LinesCard
import org.dr460nf1r3.dragoneye.core.queryview.OldResultNote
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
            result.isRefused(query) -> {
                LinesCard(onOpenLogs = { actions.links.onOpenLogs(query) })
            }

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
                val isLogql = query.language == QueryLanguage.LOGQL
                EmptyState(
                    title = stringResource(R.string.console_empty),
                    explanation =
                        stringResource(if (isLogql) R.string.console_empty_logql_hint else R.string.console_empty_hint),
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
        } else if (answer.query.language != query.language) {
            OldResultNote(answer.query.expression)
        }
        DataAge(
            time = DataTime(answer.readAt, isOutdated = problem != null),
            style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
        )
        if (answer.data.isEmpty) {
            NoResult(answer.query.language)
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

// Loki gives no series for lines that do not exist, and not a series with the value 0.
@Composable
private fun NoResult(language: QueryLanguage) {
    val isLogql = language == QueryLanguage.LOGQL
    EmptyState(
        title = stringResource(if (isLogql) R.string.console_no_lines else R.string.console_no_result),
        explanation = stringResource(if (isLogql) R.string.console_no_lines_hint else R.string.console_no_result_hint),
    )
}

private val PanelData.isEmpty: Boolean
    get() =
        errors.isEmpty() &&
            frames.all { frame -> frame.fields.all { it.column.size == 0 } }
