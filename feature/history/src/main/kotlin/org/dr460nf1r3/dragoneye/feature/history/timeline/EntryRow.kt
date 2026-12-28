package org.dr460nf1r3.dragoneye.feature.history.timeline

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.core.ui.status.look
import org.dr460nf1r3.dragoneye.core.ui.status.shownAlertName
import org.dr460nf1r3.dragoneye.core.ui.status.title

private const val SUMMARY_LINES = 2

/** Only an alert that still fires has a strong colour. With [isOneAlert] each row has the same name, so it has none. */
@Composable
internal fun EntryRow(
    entry: HistoryEntry,
    text: EntryText,
    shapes: ListItemShapes,
    isSelected: Boolean,
    isOneAlert: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val severity = entry.occurrence.severity
    SegmentedListItem(
        selected = isSelected,
        onClick = onSelect,
        shapes = shapes,
        colors = if (entry.ending == Ending.Firing) firingColors(severity) else endedColors(),
        leadingContent = { StatusMark(severity.look, contentDescription = stringResource(severity.title)) },
        supportingContent = {
            Column {
                if (!isOneAlert) Text(text.state(entry))
                Text(text.times(entry))
                entry.occurrence.summary?.let { summary ->
                    Text(summary, maxLines = SUMMARY_LINES, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        modifier = modifier,
    ) {
        Text(
            text = if (isOneAlert) text.state(entry) else shownAlertName(entry.occurrence.name),
            style = MaterialTheme.typography.titleMediumEmphasized,
        )
    }
}

@Composable
private fun firingColors(severity: AlertSeverity): ListItemColors {
    val container = MaterialTheme.colorScheme.containerOf(severity.look)
    return ListItemDefaults.segmentedColors(
        containerColor = container.color,
        contentColor = container.onColor,
        supportingContentColor = container.onColor,
    )
}

@Composable
private fun endedColors(): ListItemColors =
    ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
