package org.dr460nf1r3.dragoneye.feature.query.rule

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.query.console.alertMatchers
import org.dr460nf1r3.dragoneye.core.query.console.consoleQuery
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.ui.label.LabelChips
import org.dr460nf1r3.dragoneye.core.ui.label.Labels
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.feature.query.target.listing.Fact
import org.dr460nf1r3.dragoneye.feature.query.target.listing.Heading
import org.dr460nf1r3.dragoneye.feature.query.target.listing.ListTime
import org.dr460nf1r3.dragoneye.feature.query.target.listing.ago
import org.dr460nf1r3.dragoneye.feature.query.target.listing.date
import org.dr460nf1r3.dragoneye.feature.query.target.listing.text

/** Everything that Prometheus knows about a rule. A rule can have thousands of alerts, so the list is lazy. */
@Composable
internal fun RuleDetail(
    item: RuleOverview.Item,
    time: ListTime,
    actions: RuleActions,
    modifier: Modifier = Modifier,
) {
    val rule = item.rule
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(start = 24.dp, top = 16.dp, end = 24.dp, bottom = 24.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        item { Title(rule) }
        item { Links(rule, actions) }
        rule.evaluation.lastError?.let { error -> item { EvaluationError(error) } }
        item { Expression(rule.expression) }
        item { EvaluationFacts(item, time) }
        if (rule is Rule.Alerting && rule.annotations.isNotEmpty()) {
            item {
                Section(R.string.rules_annotations) {
                    rule.annotations.forEach { (name, text) -> Fact(name = name, value = text) }
                }
            }
        }
        if (rule.labels.isNotEmpty()) {
            item { Section(R.string.rules_labels) { LabelChips(Labels(rule.labels)) } }
        }
        if (rule is Rule.Alerting) alerts(rule.alerts, time)
    }
}

@Composable
private fun Title(rule: Rule) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        StatusMark(rule.mark, contentDescription = null, size = 56.dp)
        Column(Modifier.weight(1f)) {
            Text(
                rule.name,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmallEmphasized,
            )
            Text(rule.stateText(), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun Links(
    rule: Rule,
    actions: RuleActions,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(onClick = { actions.onOpenConsole(rule.consoleQuery()) }) {
            Text(stringResource(R.string.rules_open_console))
        }
        if (rule is Rule.Alerting && rule.state == Rule.State.FIRING) {
            FilledTonalButton(onClick = { actions.onOpenAlerts(rule.alertMatchers()) }) {
                Text(stringResource(R.string.rules_show_alerts))
            }
        }
    }
}

@Composable
private fun EvaluationError(error: String) {
    val (color, onColor) = MaterialTheme.colorScheme.containerOf(Severity.CRITICAL)
    Surface(
        color = color,
        contentColor = onColor,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        SelectionContainer { Text(error, Modifier.padding(16.dp)) }
    }
}

@Composable
private fun Expression(text: String) {
    Section(R.string.rules_expression) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            SelectionContainer {
                Text(
                    text = text,
                    modifier = Modifier.padding(16.dp),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun EvaluationFacts(
    item: RuleOverview.Item,
    time: ListTime,
) {
    val evaluation = item.rule.evaluation
    Section(R.string.rules_evaluation) {
        Fact(
            name = stringResource(R.string.rules_last_evaluation),
            value = evaluation.lastAt?.let { time.ago(it) } ?: stringResource(R.string.rules_not_evaluated),
        )
        if (evaluation.lastAt != null) {
            Fact(name = stringResource(R.string.rules_duration), value = evaluation.duration.text())
        }
        (item.rule as? Rule.Alerting)?.let { rule ->
            Fact(name = stringResource(R.string.rules_pending_period), value = rule.pendingPeriod.text())
        }
        Fact(name = stringResource(R.string.rules_interval), value = item.group.interval.text())
        Fact(name = stringResource(R.string.rules_group), value = item.group.name)
        Fact(name = stringResource(R.string.rules_file), value = item.group.file)
    }
}

private fun LazyListScope.alerts(
    alerts: List<Rule.ActiveAlert>,
    time: ListTime,
) {
    if (alerts.isNotEmpty()) {
        item { Heading(R.string.rules_alerts) }
        items(alerts) { alert -> AlertCard(alert, time) }
    }
}

// The name of the alert is the one of the rule.
@Composable
private fun AlertCard(
    alert: Rule.ActiveAlert,
    time: ListTime,
) {
    val state = stringResource(alert.state.label)
    val title = alert.since?.let { stringResource(R.string.rules_since, state, time.date(it)) } ?: state
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
            Row(Modifier, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                StatusMark(alert.state.mark, contentDescription = null, size = 24.dp)
                Text(title, style = MaterialTheme.typography.titleSmallEmphasized)
            }
            Text(stringResource(R.string.rules_value, alert.value))
            alert.annotations["summary"]?.let { Text(it) }
            LabelChips(Labels(alert.labels - "alertname"))
        }
    }
}

@Composable
private fun Section(
    @StringRes title: Int,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Heading(title)
        content()
    }
}
