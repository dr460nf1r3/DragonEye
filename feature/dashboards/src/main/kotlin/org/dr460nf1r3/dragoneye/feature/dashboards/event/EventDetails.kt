package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import org.dr460nf1r3.dragoneye.core.chart.event.EventIcon
import org.dr460nf1r3.dragoneye.core.chart.event.name
import org.dr460nf1r3.dragoneye.core.chart.event.rememberPlainText
import org.dr460nf1r3.dragoneye.core.chart.time.text
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.look.alertTitle
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.serverLine
import org.dr460nf1r3.dragoneye.core.model.serverText
import org.dr460nf1r3.dragoneye.core.ui.address.ServerAddress
import org.dr460nf1r3.dragoneye.core.ui.address.addressOpener
import org.dr460nf1r3.dragoneye.core.ui.button.OtherButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.label.LabelChips
import org.dr460nf1r3.dragoneye.core.ui.label.Labels
import org.dr460nf1r3.dragoneye.core.ui.label.Pill
import org.dr460nf1r3.dragoneye.core.ui.label.PillText
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.Fact
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import java.time.ZoneId

private const val EXPRESSION_LIMIT = 4_000

/** All annotations and alerts at one place of a chart. */
@Composable
internal fun EventDetails(
    details: EventSheet.Details,
    zone: ZoneId,
    onSignIn: () -> Unit,
    onAction: (AnnotationAction) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val only = details.events.singleOrNull()?.event
    ChoicePage(
        title = only?.shownName() ?: stringResource(R.string.dashboards_events),
        onClose = onClose,
        modifier = modifier,
        mark = only?.let { { EventIcon(it) } },
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sectionGap),
            modifier = Modifier.weight(1f, fill = false),
        ) {
            details.error?.let { error ->
                item { ErrorCard(error = error, onRetry = null, onSignIn = onSignIn) }
            }
            items(details.events) { shown ->
                EventPart(
                    shown = shown,
                    zone = zone,
                    hasHeading = only == null,
                    isEnabled = !details.isBusy,
                    onAction = onAction,
                )
            }
            if (details.hidden > 0) {
                item { HiddenEvents(details.hidden) }
            }
        }
    }
}

@Composable
private fun HiddenEvents(count: Int) =
    Text(pluralStringResource(R.plurals.dashboards_event_hidden, count = count, count))

@Composable
private fun EventPart(
    shown: ShownEvent,
    zone: ZoneId,
    hasHeading: Boolean,
    isEnabled: Boolean,
    onAction: (AnnotationAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap)) {
        if (hasHeading) EventHeading(shown.event)
        when (val event = shown.event) {
            is ChartEvent.Annotation -> {
                AnnotationFacts(event, zone)
                AnnotationButtons(shown = shown, annotation = event, isEnabled = isEnabled, onAction = onAction)
            }

            is ChartEvent.AlertState -> {
                AlertFacts(event, zone)
            }
        }
    }
}

@Composable
private fun EventHeading(event: ChartEvent) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EventIcon(event)
        Text(
            text = event.shownName(),
            style = MaterialTheme.typography.titleLargeEmphasized,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun ChartEvent.shownName(): String =
    when (this) {
        is ChartEvent.Annotation -> title?.let(::serverLine) ?: stringResource(R.string.dashboards_annotation)
        is ChartEvent.AlertState -> name()
    }

@Composable
private fun AnnotationFacts(
    annotation: ChartEvent.Annotation,
    zone: ZoneId,
) {
    val text = rememberPlainText(annotation)
    if (!text.isNullOrEmpty()) LinkedText(text)
    Fact(name = stringResource(R.string.dashboards_event_time), value = annotation.period(zone))
    if (annotation.tags.isNotEmpty()) Tags(annotation)
    annotation.author?.let { Fact(name = stringResource(R.string.dashboards_event_author), value = serverLine(it)) }
}

@Composable
private fun Tags(annotation: ChartEvent.Annotation) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Text(
            text = stringResource(R.string.dashboards_event_tags),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
        ChipRow { annotation.tags.forEach { Pill(PillText(serverLine(it))) } }
    }
}

@Composable
private fun AlertFacts(
    alert: ChartEvent.AlertState,
    zone: ZoneId,
) {
    Fact(name = stringResource(R.string.dashboards_event_time), value = alert.period(zone))
    alert.severity?.let { severity ->
        Fact(
            name = stringResource(R.string.dashboards_event_severity),
            value = stringResource(alertTitle(severity)),
        )
    }
    if (alert.labels.isNotEmpty()) LabelChips(Labels(alert.labels))
    if (alert.expression.isNotEmpty()) {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(
                text = stringResource(R.string.dashboards_event_expression),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = serverText(alert.expression, EXPRESSION_LIMIT),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            )
        }
    }
}

@Composable
private fun AnnotationButtons(
    shown: ShownEvent,
    annotation: ChartEvent.Annotation,
    isEnabled: Boolean,
    onAction: (AnnotationAction) -> Unit,
) {
    if (shown.isEditable || shown.isDeletable) {
        ChipRow {
            if (shown.isEditable) {
                SecondButton(
                    text = stringResource(R.string.dashboards_edit),
                    onClick = { onAction(AnnotationAction.Edit(annotation)) },
                    isEnabled = isEnabled,
                )
            }
            if (shown.isDeletable) {
                val text = stringResource(R.string.dashboards_delete)
                val ask = { onAction(AnnotationAction.AskDeletion(annotation)) }
                if (shown.isEditable) {
                    OtherButton(text, ask, isEnabled = isEnabled)
                } else {
                    SecondButton(text, ask, isEnabled = isEnabled)
                }
            }
        }
    }
}

@Composable
private fun LinkedText(text: String) {
    val style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
    val opener = addressOpener()
    Text(
        text =
            remember(text, style, opener) {
                buildAnnotatedString {
                    append(text)
                    webAddressesIn(text).forEach { place ->
                        val address = text.substring(place)
                        val link =
                            LinkAnnotation.Clickable(address, TextLinkStyles(style)) {
                                opener.open(ServerAddress(address))
                            }
                        addLink(link, start = place.first, end = place.last + 1)
                    }
                }
            },
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
@ReadOnlyComposable
internal fun ChartEvent.period(zone: ZoneId): String {
    val time = timeText(zone)
    val end = end
    val start = time.moment(start)
    return when {
        end == null -> {
            start
        }

        this is ChartEvent.AlertState && isActive -> {
            val since = if (isStartKnown) R.string.dashboards_event_since else R.string.dashboards_event_before
            stringResource(since, start, time.moment(end))
        }

        this is ChartEvent.AlertState && !isStartKnown -> {
            stringResource(R.string.dashboards_event_before_until, start, time.moment(end))
        }

        else -> {
            TimeRange(this.start, end).toWindow().text(zone)
        }
    }
}
