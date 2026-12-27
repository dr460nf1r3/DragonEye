package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.health.HealthProblem
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.feature.health.R
import org.dr460nf1r3.dragoneye.feature.health.report.Fact
import org.dr460nf1r3.dragoneye.feature.health.report.ServiceContent
import org.dr460nf1r3.dragoneye.feature.health.report.severity

private val INSET = 16.dp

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
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = INSET)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier.padding(horizontal = INSET).semantics(mergeDescendants = true) { heading() },
            ) {
                StatusMark(report.severity, contentDescription = stringResource(report.severity.label))
                Text(stringResource(report.service.label), style = MaterialTheme.typography.titleLargeEmphasized)
            }
            report.gaps.forEach { GapLine(report.service, it) }
            content.facts.forEach { fact ->
                if (fact.problem == null) {
                    FactLine(fact)
                } else {
                    ProblemLine(fact, fact.problem, actions)
                }
            }
        }
    }
}

// Both are on one line if they fit, which a large font decides.
@Composable
private fun FactLine(fact: Fact) {
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.padding(horizontal = INSET).fillMaxWidth().semantics(mergeDescendants = true) {},
    ) {
        Text(
            text = fact.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp).align(Alignment.CenterVertically),
        )
        Text(fact.value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ProblemLine(
    fact: Fact,
    problem: HealthProblem,
    actions: StackHealthActions,
) {
    MarkedLine(fact, problem.severity) {
        if (problem == HealthProblem.TARGETS_DOWN) {
            OpenButton(R.string.health_show_targets, actions.onOpenTargets)
        } else if (problem == HealthProblem.RULES_FAIL) {
            OpenButton(R.string.health_show_rules, actions.onOpenRules)
        }
    }
}

@Composable
private fun OpenButton(
    @StringRes label: Int,
    onClick: () -> Unit,
) {
    Button(onClick = onClick, modifier = Modifier.padding(top = 4.dp)) { Text(stringResource(label)) }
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
