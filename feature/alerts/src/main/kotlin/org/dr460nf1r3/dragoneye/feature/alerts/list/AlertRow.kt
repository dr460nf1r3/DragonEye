package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.NAME_LABEL
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.look.look
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.ui.choice.SelectableRow
import org.dr460nf1r3.dragoneye.core.ui.choice.SwipeAction
import org.dr460nf1r3.dragoneye.core.ui.choice.SwipeRow
import org.dr460nf1r3.dragoneye.core.ui.choice.rememberSwipeState
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.shownAlertName
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.component.ownLabels
import org.dr460nf1r3.dragoneye.feature.alerts.component.quietReason
import org.dr460nf1r3.dragoneye.feature.alerts.component.startText
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private val MARK_SIZE = 40.dp
private const val LINES = 2

/**
 * A swipe to the end acknowledges, and a swipe to the start opens the sheet for a silence. A selection has its own
 * actions for all of its rows, so a row has none while it lasts.
 */
@Composable
internal fun SwipeableAlertRow(
    row: AlertRowState,
    time: ShownTime,
    onOpen: () -> Unit,
    onSelect: () -> Unit,
    onAcknowledge: () -> Unit,
    onSilence: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val swipe = rememberSwipeState()
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val shapes = ListItemDefaults.segmentedShapes(index = row.index, count = row.count)
    val isOpen = row.alert.state != AlertState.SILENCED
    val acknowledge =
        SwipeAction(stringResource(R.string.alerts_acknowledge), Icons.drawable.ui_done, colors.primaryContainer) {
            scope.launch { swipe.reset() }
            onAcknowledge()
        }
    val silence =
        SwipeAction(stringResource(R.string.alerts_silence), R.drawable.alerts_silence, colors.tertiaryContainer) {
            scope.launch { swipe.reset() }
            onSilence()
        }
    SwipeRow(
        shape = shapes.shape,
        toStart = silence,
        toEnd = acknowledge.takeIf { isOpen },
        state = swipe,
        isEnabled = !row.isRunning && row.isSelected == null,
        modifier = modifier,
    ) { rowModifier ->
        SelectableRow(
            isSelected = row.isSelected,
            onOpen = onOpen,
            onToggle = onSelect,
            shapes = shapes,
            leadingContent = { Mark(row) },
            trailingContent = if (isOpen) null else { -> SilencedIcon() },
            overlineContent = if (NAME_LABEL in row.shared) null else { -> Text(shownAlertName(row.alert.name)) },
            supportingContent = { Details(row, time) },
            modifier = rowModifier,
        ) {
            Text(
                text = row.alert.summary ?: shownAlertName(row.alert.name),
                maxLines = LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** An alert below the heading of its group. */
internal data class AlertRowState(
    val alert: Alert,
    /** The one that keeps the alert quiet for the longest time. */
    val silence: Silence?,
    /** The names of the labels that the heading shows. */
    val shared: List<String>,
    val index: Int,
    val count: Int,
    val isRunning: Boolean,
    /** True if nobody knows whether the alert still fires. */
    val isStale: Boolean = false,
    /** Null while no alert is selected. */
    val isSelected: Boolean? = null,
)

@Composable
private fun Mark(row: AlertRowState) {
    if (row.isRunning) {
        val description = stringResource(R.string.alerts_running)
        LoadingIndicator(Modifier.size(MARK_SIZE).semantics { contentDescription = description })
    } else {
        StatusMark(
            severity = row.alert.severity.look,
            contentDescription = stringResource(row.alert.severity.title),
            size = MARK_SIZE,
        )
    }
}

@Composable
private fun SilencedIcon() {
    Icon(painterResource(R.drawable.alerts_silence), contentDescription = null)
}

@Composable
private fun Details(
    row: AlertRowState,
    time: ShownTime,
) {
    val labels = row.alert.ownLabels(row.shared)
    Column {
        if (labels.isNotEmpty()) Text(labels, maxLines = LINES, overflow = TextOverflow.Ellipsis)
        Text(row.alert.quietReason(row.silence, time) ?: row.alert.startText(time, row.isStale))
    }
}
