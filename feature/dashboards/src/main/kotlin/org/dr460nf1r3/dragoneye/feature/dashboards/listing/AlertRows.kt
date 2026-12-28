package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems.Unread
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.State
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.shownAlertName
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.moment
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.PanelMessage

/** The rules or the alerts of Prometheus, or the reason why the app has none for this panel. */
@Composable
internal fun AlertRows(
    content: PanelContent.Listing,
    items: AlertItems,
    time: ShownTime,
    isLarge: Boolean,
    onAction: (ListingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val unread = items.unread
    val isNumber = (content as? AlertListContent)?.view == AlertListContent.View.NUMBER
    val lines = remember(items) { items.lines() }
    if (unread != null && unread.kind != Unread.Kind.ALSO_GRAFANA) {
        UnreadMessage(unread, isLarge, modifier)
    } else if (isNumber || lines.values.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
            if (unread != null && isLarge) {
                Text(
                    text = stringResource(R.string.dashboards_alerts_also_grafana),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isNumber) {
                RuleCount(items.count)
            } else {
                Lines(lines, isLarge) { AlertOrGroup(line = it, time = time, isLarge = isLarge, onAction = onAction) }
            }
        }
    } else {
        PanelMessage(
            severity = Severity.NEUTRAL,
            title = stringResource(R.string.dashboards_alerts_empty),
            modifier = modifier,
            explanation = unread?.let { stringResource(R.string.dashboards_alerts_also_grafana) },
            isLarge = isLarge,
        )
    }
}

/** One section without a label has no heading, because it is the whole list. */
internal fun AlertItems.lines(): ListingLines<AlertLine> =
    ListingLines(
        sections.flatMap { section ->
            val rows = section.rows.map(AlertLine::Alert)
            val isAll = sections.size == 1 && section.labels.isNullOrEmpty()
            if (isAll) rows else listOf(AlertLine.Group(section.labels)) + rows
        },
    )

@Composable
private fun UnreadMessage(
    unread: Unread,
    isLarge: Boolean,
    modifier: Modifier = Modifier,
) {
    val (title, explanation) =
        when (unread.kind) {
            Unread.Kind.GRAFANA, Unread.Kind.ALSO_GRAFANA -> {
                stringResource(R.string.dashboards_alerts_of_grafana) to
                    stringResource(R.string.dashboards_alerts_of_grafana_hint)
            }

            Unread.Kind.FOLDER -> {
                stringResource(R.string.dashboards_alerts_of_folder, unread.name) to
                    stringResource(R.string.dashboards_alerts_of_grafana_hint)
            }

            Unread.Kind.SOURCE -> {
                stringResource(R.string.dashboards_alerts_of_source, unread.name) to
                    stringResource(R.string.dashboards_alerts_of_source_hint)
            }

            Unread.Kind.STATES -> {
                stringResource(R.string.dashboards_alerts_states) to
                    stringResource(R.string.dashboards_alerts_states_hint)
            }
        }
    PanelMessage(
        severity = Severity.INFO,
        title = title,
        modifier = modifier,
        explanation = explanation,
        isLarge = isLarge,
    )
}

@Composable
private fun RuleCount(
    count: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.fillMaxSize(),
    ) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.displayLargeEmphasized,
            textAlign = TextAlign.Center,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 96.sp),
            modifier = Modifier.weight(1f, fill = false),
        )
        Text(
            text = LocalResources.current.getQuantityString(R.plurals.dashboards_alerts_rules, count),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AlertOrGroup(
    line: AlertLine,
    time: ShownTime,
    isLarge: Boolean,
    onAction: (ListingAction) -> Unit,
) {
    when (line) {
        is AlertLine.Group -> {
            ListingHeading(line.labels?.text() ?: stringResource(R.string.dashboards_alerts_no_group))
        }

        is AlertLine.Alert -> {
            AlertRow(row = line.row, time = time, isLarge = isLarge, onAction = onAction)
        }
    }
}

@Composable
private fun AlertRow(
    row: AlertItems.Row,
    time: ShownTime,
    isLarge: Boolean,
    onAction: (ListingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isFiring = row.state == State.FIRING
    val state = stringResource(row.state.title)
    val since = row.since?.let { stringResource(R.string.dashboards_alerts_since, state, time.moment(it)) } ?: state
    ListingRow(
        title = shownAlertName(row.name.ifEmpty { null }),
        details = ListingDetails(listOf(listOfNotNull(since, countText(row)).joinToString(" · "), row.labels.text())),
        isLarge = isLarge,
        modifier = modifier,
        clickLabel = stringResource(if (isFiring) R.string.dashboards_alerts_open else R.string.dashboards_alerts_rule),
        onClick = {
            val alert = mapOf("alertname" to row.name) + row.labels
            onAction(if (isFiring) ListingAction.OpenAlerts(alert) else ListingAction.OpenRule(row.name))
        },
        state = row.state.mark,
    )
}

// An alert is one row, so only a rule has a number.
@Composable
@ReadOnlyComposable
private fun countText(row: AlertItems.Row): String? {
    val alerts = row.alerts ?: return null
    val resources = LocalResources.current
    val shown = resources.getQuantityString(R.plurals.dashboards_alerts_count, alerts.shown, alerts.shown)
    val hidden = resources.getQuantityString(R.plurals.dashboards_alerts_hidden, alerts.hidden, alerts.hidden)
    return when {
        alerts.hidden > 0 -> "$shown, $hidden"
        alerts.shown > 0 -> shown
        else -> null
    }
}

private fun Map<String, String>.text() = entries.joinToString { (name, value) -> "$name: $value" }

private val State.mark: Severity
    get() =
        when (this) {
            State.FIRING -> Severity.CRITICAL
            State.PENDING -> Severity.WARNING
            State.INACTIVE -> Severity.OK
        }

@get:StringRes
private val State.title: Int
    get() =
        when (this) {
            State.FIRING -> R.string.dashboards_alerts_firing
            State.PENDING -> R.string.dashboards_alerts_pending
            State.INACTIVE -> R.string.dashboards_alerts_inactive
        }
