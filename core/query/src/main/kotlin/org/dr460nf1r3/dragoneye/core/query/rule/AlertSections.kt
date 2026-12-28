package org.dr460nf1r3.dragoneye.core.query.rule

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems.Section
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.View
import org.dr460nf1r3.dragoneye.core.query.console.alertMatchers

/** The rows for the chosen [rules], which are in their order. Only a view with groups has more than one section. */
internal fun sectionsOf(
    rules: List<Rule.Alerting>,
    content: AlertListContent,
): List<Section> {
    val selection = AlertSelection(content)
    val shown = rules.take(content.limit.coerceAtLeast(0))
    return when (content.view) {
        View.NUMBER -> emptyList()
        View.GROUPS -> groupsOf(rules, content.groups, selection)
        View.RULES -> listOf(Section(labels = null, rows = shown.map { it.row(selection) }))
        View.RULES_AND_ALERTS -> listOf(Section(labels = null, rows = shown.flatMap { it.rows(selection) }))
    }.filter { it.rows.isNotEmpty() }
}

/**
 * The alerts in groups by the labels [names]. The alerts of a rule are in groups only if the rule has each label of a
 * group. The rest is the last section.
 *
 * Ported from public/app/plugins/panel/alertlist/unified-alerting/GroupedView.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun groupsOf(
    rules: List<Rule.Alerting>,
    names: List<String>,
    selection: AlertSelection,
): List<Section> {
    val (inGroups, others) =
        rules.partition { rule -> names.all { name -> rule.alerts.any { !it.labels[name].isNullOrEmpty() } } }
    val groups =
        inGroups
            .flatMap { it.alerts }
            .groupBy { alert -> names.associateWith { alert.labels[it].orEmpty() } }
    return groups.map { (labels, alerts) -> Section(labels, selection.alertsOf(alerts).map { it.row() }) } +
        Section(labels = null, rows = selection.alertsOf(others.flatMap { it.alerts }).map { it.row() })
}

private fun Rule.Alerting.rows(selection: AlertSelection): List<Row> =
    listOf(row(selection)) + selection.alertsOf(alerts).map { it.row() }

private fun Rule.Alerting.row(selection: AlertSelection): Row {
    val accepted = alerts.count(selection::accepts)
    return Row(
        name = name,
        state = state.shown,
        since = since,
        labels = alertMatchers().associate { it.name to it.value } - NAME_LABEL,
        alerts = AlertItems.Alerts(shown = accepted, hidden = alerts.size - accepted),
    )
}

private fun Rule.ActiveAlert.row(): Row =
    Row(name = labels[NAME_LABEL].orEmpty(), state = state.shown, since = since, labels = labels - NAME_LABEL)
