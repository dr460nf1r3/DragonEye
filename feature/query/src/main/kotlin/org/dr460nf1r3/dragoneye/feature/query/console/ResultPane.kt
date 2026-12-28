package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Booleans
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Texts
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Times
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.state.DataAge
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.query.R
import java.time.ZoneId

private const val MAX_MESSAGE_LINES = 4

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
                RunError(result.problem, actions)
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

// The same query fails again, so an error of the query has no button to try again.
@Composable
private fun RunError(
    error: StackError,
    actions: ConsoleActions,
) {
    if (error is StackError.QueryFailed) {
        EmptyState(title = error.message().title, explanation = error.message, severity = error.severity)
    } else {
        ErrorState(error = error, onRetry = actions.onRun, onSignIn = actions.links.common.onSignIn)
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
        if (isRunning) {
            val description = stringResource(R.string.console_running)
            LinearWavyProgressIndicator(Modifier.fillMaxWidth().semantics { contentDescription = description })
        }
        if (problem != null) {
            ErrorCard(
                error = problem,
                onRetry = actions.onRun.takeUnless { problem is StackError.QueryFailed },
                onSignIn = actions.links.common.onSignIn,
                maxLines = MAX_MESSAGE_LINES,
            )
            if (answer.query.expression != query.expression) {
                Text(
                    text = stringResource(R.string.console_old_result, answer.query.expression),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
