package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.event.rememberPlainText
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.serverLine
import org.dr460nf1r3.dragoneye.core.model.serverText
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.event.period
import java.time.Instant
import java.time.ZoneId

private const val TEXT_LIMIT = 1_000

/** The annotations of the stack, each with the parts that the panel shows. */
@Composable
internal fun AnnotationRows(
    content: PanelContent.Listing,
    items: AnnotationItems,
    zone: ZoneId,
    isLarge: Boolean,
    onAction: (ListingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val parts = content as? AnnotationListContent ?: AnnotationListContent()
    val lines = remember(items) { ListingLines(items.rows.map(::AnnotationLine)) }
    if (lines.values.isEmpty()) {
        PanelMessage(Severity.NEUTRAL, stringResource(R.string.dashboards_annotation_list_empty), modifier)
    } else {
        Lines(lines, isLarge, modifier) { line ->
            AnnotationRow(row = line.row, parts = parts, zone = zone, isLarge = isLarge, onAction = onAction)
        }
    }
}

@Composable
private fun AnnotationRow(
    row: AnnotationItems.Row,
    parts: AnnotationListContent,
    zone: ZoneId,
    isLarge: Boolean,
    onAction: (ListingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val annotation = row.annotation
    val text = rememberPlainText(annotation)
    val title =
        when {
            text == null -> ""
            text.isBlank() -> stringResource(R.string.dashboards_annotation)
            isLarge -> serverText(text, TEXT_LIMIT)
            else -> serverLine(text)
        }
    val details =
        listOfNotNull(
            annotation.period(zone).takeIf { parts.hasTime && annotation.start > Instant.EPOCH },
            annotation.tags.joinToString(transform = ::serverLine).takeIf { parts.hasTags && it.isNotEmpty() },
            annotation.author?.takeIf { parts.hasAuthor }?.let(::serverLine),
        )
    ListingRow(
        title = title,
        details = ListingDetails(if (isLarge) details else listOf(details.joinToString(" · "))),
        isLarge = isLarge,
        modifier = modifier,
        clickLabel = stringResource(R.string.dashboards_annotation_list_open),
        onClick =
            row.target?.let { target ->
                { onAction(ListingAction.OpenLink(ResolvedLink(title, target), row.panel)) }
            },
    )
}
