package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventNotice
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.serverLine
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.SheetColumn
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
internal fun AnnotationsSheet(
    settings: EventSettings,
    onAction: (EventAction) -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) { AnnotationSwitches(settings, onAction) }
}

/** A switch for each query that the dashboard offers, and one for the alert states. */
@Composable
internal fun AnnotationSwitches(
    settings: EventSettings,
    onAction: (EventAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    SheetColumn(modifier) {
        Text(
            text = stringResource(R.string.dashboards_annotations),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            modifier = Modifier.semantics { heading() },
        )
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            val count = settings.queries.size + 1
            settings.queries.forEachIndexed { index, query ->
                val isSupported = query.source != AnnotationQuery.Source.Unsupported
                SwitchRow(
                    name = serverLine(query.name),
                    hint = query.source.hint(),
                    isOn = query.isOn && isSupported,
                    onChange = { onAction(EventAction.SwitchQuery(query.name, it)) },
                    isEnabled = isSupported,
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
                )
            }
            SwitchRow(
                name = stringResource(R.string.dashboards_alert_states),
                hint = stringResource(R.string.dashboards_alert_states_hint),
                isOn = settings.hasAlertStates,
                onChange = { onAction(EventAction.SwitchAlertStates(it)) },
                shapes = ListItemDefaults.segmentedShapes(index = count - 1, count = count),
            )
        }
        settings.notices.forEach { notice ->
            NoticeCard(severity = notice.severity, title = notice.title(), explanation = notice.explanation())
        }
    }
}

/** The worst of the notices, for the mark in the menu. Null if there is none. */
internal val List<EventNotice>.worst: Severity?
    get() = map { it.severity }.maxByOrNull((Severity.entries - Severity.NEUTRAL)::indexOf)

private val EventNotice.severity: Severity
    get() =
        when (this) {
            is EventNotice.Unsupported, is EventNotice.Limited -> Severity.INFO
            EventNotice.AlertsIncomplete -> Severity.WARNING
            is EventNotice.Failed -> error.severity
            is EventNotice.AlertsFailed -> error.severity
        }

@Composable
@ReadOnlyComposable
private fun AnnotationQuery.Source.hint(): String =
    when (this) {
        is AnnotationQuery.Source.ThisDashboard -> {
            stringResource(R.string.dashboards_query_dashboard)
        }

        is AnnotationQuery.Source.Tagged -> {
            stringResource(R.string.dashboards_query_tags, tags.joinToString { serverLine(it) })
        }

        is AnnotationQuery.Source.Prometheus -> {
            stringResource(R.string.dashboards_query_prometheus)
        }

        AnnotationQuery.Source.Unsupported -> {
            stringResource(R.string.dashboards_query_unsupported)
        }
    }

@Composable
@ReadOnlyComposable
private fun EventNotice.title(): String =
    when (this) {
        is EventNotice.Unsupported -> {
            stringResource(R.string.dashboards_notice_unsupported, serverLine(query))
        }

        is EventNotice.Limited -> {
            stringResource(R.string.dashboards_notice_limited, serverLine(query))
        }

        is EventNotice.Failed -> {
            stringResource(Icons.string.ui_name_and_value, serverLine(query), error.message().title)
        }

        EventNotice.AlertsIncomplete -> {
            stringResource(R.string.dashboards_notice_alerts_incomplete)
        }

        is EventNotice.AlertsFailed -> {
            val alerts = stringResource(R.string.dashboards_alert_states)
            stringResource(Icons.string.ui_name_and_value, alerts, error.message().title)
        }
    }

@Composable
@ReadOnlyComposable
private fun EventNotice.explanation(): String =
    when (this) {
        is EventNotice.Unsupported -> stringResource(R.string.dashboards_notice_unsupported_hint)
        is EventNotice.Limited -> limitHint(limit)
        is EventNotice.Failed -> error.message().explanation
        EventNotice.AlertsIncomplete -> stringResource(R.string.dashboards_notice_alerts_incomplete_hint)
        is EventNotice.AlertsFailed -> error.message().explanation
    }

@Composable
@ReadOnlyComposable
private fun limitHint(limit: Int): String =
    pluralStringResource(R.plurals.dashboards_notice_limited_hint, count = limit, limit)
