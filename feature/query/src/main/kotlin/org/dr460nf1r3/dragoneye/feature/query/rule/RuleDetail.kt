package org.dr460nf1r3.dragoneye.feature.query.rule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.NAME_LABEL
import org.dr460nf1r3.dragoneye.core.query.console.alertMatchers
import org.dr460nf1r3.dragoneye.core.query.console.consoleQuery
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.ui.label.LabelChips
import org.dr460nf1r3.dragoneye.core.ui.label.Labels
import org.dr460nf1r3.dragoneye.core.ui.layout.CardColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Fact
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.layout.SectionHeading
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.layout.headingItem
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.core.ui.theme.Spacing
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.age
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.feature.query.listing.text
import org.dr460nf1r3.dragoneye.feature.query.listing.uniqueIds
import java.time.temporal.ChronoUnit

/** Everything that Prometheus knows about a rule. A rule can have thousands of alerts, so the list is lazy. */
@Composable
internal fun RuleDetail(
    item: RuleOverview.Item,
    time: ShownTime,
    actions: RuleActions,
    modifier: Modifier = Modifier,
) {
    val rule = item.rule
    val alerts = (rule as? Rule.Alerting)?.alerts.orEmpty()
    val alertIds = remember(alerts) { alerts.uniqueIds { it.labels.toString() } }
    val spacing = MaterialTheme.spacing
    val part = Modifier.padding(top = spacing.partGap)
    val section = Modifier.padding(top = spacing.sectionGap)
    LazyColumn(
        contentPadding =
            PaddingValues(
                start = spacing.sheetMargin,
                end = spacing.sheetMargin,
                bottom = spacing.sheetMargin,
            ),
        modifier = modifier.fillMaxWidth(),
    ) {
        item { Title(rule) }
        item { Links(rule, actions, part) }
        rule.evaluation.lastError?.let { error -> item { EvaluationError(error, part) } }
        item { Expression(rule.expression, section) }
        item { EvaluationFacts(item, time, section) }
        if (rule is Rule.Alerting && rule.annotations.isNotEmpty()) {
            item {
                Section(stringResource(R.string.rules_annotations), section) {
                    rule.annotations.forEach { (name, text) -> Fact(name = name, value = text) }
                }
            }
        }
        if (rule.labels.isNotEmpty()) {
            item { Section(stringResource(R.string.rules_labels), section) { LabelChips(Labels(rule.labels)) } }
        }
        alerts(alerts = alerts, ids = alertIds, time = time, spacing = spacing)
    }
}

@Composable
private fun Title(rule: Rule) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap),
    ) {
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
    modifier: Modifier = Modifier,
) {
    ChipRow(modifier) {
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
private fun EvaluationError(
    error: String,
    modifier: Modifier = Modifier,
) {
    val (color, onColor) = MaterialTheme.colorScheme.containerOf(Severity.CRITICAL)
    Surface(
        color = color,
        contentColor = onColor,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        SelectionContainer { Text(error, Modifier.padding(MaterialTheme.spacing.cardPadding)) }
    }
}

@Composable
private fun Expression(
    text: String,
    modifier: Modifier = Modifier,
) {
    Section(stringResource(R.string.rules_expression), modifier) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            SelectionContainer {
                Text(
                    text = text,
                    modifier = Modifier.padding(MaterialTheme.spacing.cardPadding),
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
    time: ShownTime,
    modifier: Modifier = Modifier,
) {
    val evaluation = item.rule.evaluation
    Section(stringResource(R.string.rules_evaluation), modifier) {
        Fact(
            name = stringResource(R.string.rules_last_evaluation),
            value =
                evaluation.lastAt?.let { time.age(it, ChronoUnit.SECONDS) }
                    ?: stringResource(R.string.rules_not_evaluated),
        )
        if (evaluation.lastAt != null) {
            Fact(name = stringResource(R.string.query_duration), value = evaluation.duration.text())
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
    ids: List<String>,
    time: ShownTime,
    spacing: Spacing,
) {
    if (alerts.isNotEmpty()) {
        item { SectionHeading(stringResource(R.string.rules_alerts), Modifier.headingItem(isFirst = false)) }
        itemsIndexed(alerts, key = { index, _ -> ids[index] }) { index, alert ->
            AlertCard(alert, time, Modifier.gapAbove(index, spacing.cardGap))
        }
    }
}

// The name of the alert is the one of the rule.
@Composable
private fun AlertCard(
    alert: Rule.ActiveAlert,
    time: ShownTime,
    modifier: Modifier = Modifier,
) {
    val state = stringResource(alert.state.label)
    val title =
        alert.since?.let { stringResource(R.string.rules_since, state, timeText(time.zone).moment(it)) } ?: state
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        CardColumn(gap = MaterialTheme.spacing.itemGap) {
            Row(Modifier, Arrangement.spacedBy(MaterialTheme.spacing.markGap), Alignment.CenterVertically) {
                StatusMark(alert.state.mark, contentDescription = null, size = 24.dp)
                Text(title, style = MaterialTheme.typography.titleSmallEmphasized)
            }
            Text(stringResource(R.string.rules_value, alert.value))
            alert.annotations["summary"]?.let { Text(it) }
            LabelChips(Labels(alert.labels - NAME_LABEL))
        }
    }
}
