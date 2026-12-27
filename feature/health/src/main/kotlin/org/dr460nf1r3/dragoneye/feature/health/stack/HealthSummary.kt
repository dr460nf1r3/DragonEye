package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorAction
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.feature.health.R
import org.dr460nf1r3.dragoneye.feature.health.report.StackReport

private val MARK = 64.dp

/** The hero of the screen. An error of several services has its button only here. */
@Composable
internal fun HealthSummary(
    report: StackReport,
    readAt: String,
    isRefreshing: Boolean,
    actions: StackHealthActions,
    modifier: Modifier = Modifier,
) {
    val container = MaterialTheme.colorScheme.containerOf(report.severity)
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = container.color,
        contentColor = container.onColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(20.dp)) {
            Headline(report, readAt)
            SummaryButtons(report, isRefreshing, actions)
        }
    }
}

@Composable
private fun Headline(
    report: StackReport,
    readAt: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        StatusMark(report.severity, contentDescription = null, size = MARK)
        Column {
            Text(report.title(), style = MaterialTheme.typography.headlineSmallEmphasized)
            if (!report.isComplete) Text(stringResource(R.string.health_incomplete))
            Text(stringResource(R.string.health_read_at, readAt))
        }
    }
}

@Composable
private fun SummaryButtons(
    report: StackReport,
    isRefreshing: Boolean,
    actions: StackHealthActions,
) {
    val color = LocalContentColor.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        report.solvable.forEach { error ->
            ErrorAction(error = error, onRetry = actions.onRefresh, onSignIn = actions.onSignIn)
        }
        OutlinedButton(
            onClick = actions.onRefresh,
            enabled = !isRefreshing,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
            border = BorderStroke(width = 1.dp, color = color),
        ) {
            Text(stringResource(R.string.health_check_again))
        }
    }
}

@Composable
@ReadOnlyComposable
private fun StackReport.title(): String =
    if (problems.isEmpty()) {
        stringResource(R.string.health_good)
    } else {
        val count = problems.size
        pluralStringResource(id = R.plurals.health_problems, count = count, count)
    }
