package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.health.HealthProblem
import org.dr460nf1r3.dragoneye.core.ui.layout.CardColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.FactRow
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.health.R
import org.dr460nf1r3.dragoneye.feature.health.report.HealthFact
import org.dr460nf1r3.dragoneye.feature.health.report.ServiceContent
import org.dr460nf1r3.dragoneye.feature.health.report.severity

@Composable
internal fun ServiceCard(
    content: ServiceContent,
    actions: StackHealthActions,
    modifier: Modifier = Modifier,
) {
    val report = content.report
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        CardColumn(gap = MaterialTheme.spacing.itemGap) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap),
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier.semantics(mergeDescendants = true) { heading() },
            ) {
                StatusMark(report.severity, contentDescription = stringResource(report.severity.label))
                Text(stringResource(report.service.label), style = MaterialTheme.typography.titleLargeEmphasized)
            }
            report.gaps.forEach { GapLine(report.service, it) }
            content.facts.forEach { fact ->
                if (fact.problem == null) {
                    FactRow(fact.label) { Text(fact.value, style = MaterialTheme.typography.bodyLarge) }
                } else {
                    ProblemLine(fact, fact.problem, actions)
                }
            }
        }
    }
}

@Composable
private fun ProblemLine(
    fact: HealthFact,
    problem: HealthProblem,
    actions: StackHealthActions,
) {
    val action: (@Composable () -> Unit)? =
        if (problem == HealthProblem.TARGETS_DOWN) {
            { OpenButton(R.string.health_show_targets, actions.onOpenTargets) }
        } else if (problem == HealthProblem.RULES_FAIL) {
            { OpenButton(R.string.health_show_rules, actions.onOpenRules) }
        } else {
            null
        }
    NoticeCard(severity = problem.severity, title = fact.label, explanation = fact.value, content = action)
}

@Composable
private fun OpenButton(
    @StringRes label: Int,
    onClick: () -> Unit,
) {
    Button(onClick) { Text(stringResource(label)) }
}

@get:StringRes
private val Severity.label: Int
    get() =
        when (this) {
            Severity.OK -> R.string.health_mark_ok
            Severity.INFO -> R.string.health_mark_info
            Severity.WARNING -> R.string.health_mark_warning
            Severity.CRITICAL -> R.string.health_mark_critical
            Severity.NEUTRAL -> R.string.health_mark_unknown
        }
