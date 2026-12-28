package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.NAME_LABEL
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.look
import org.dr460nf1r3.dragoneye.core.ui.status.shownAlertName
import org.dr460nf1r3.dragoneye.core.ui.status.title
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.component.ownLabels
import org.dr460nf1r3.dragoneye.feature.alerts.component.quietReason
import org.dr460nf1r3.dragoneye.feature.alerts.component.startText
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private val MARK_SIZE = 40.dp
private const val LINES = 2

// A shorter way is easy to make by accident while the list scrolls.
private const val SWIPE_SHARE = 0.4f

/** A swipe to the end acknowledges, and a swipe to the start opens the sheet for a silence. */
@Composable
internal fun SwipeableAlertRow(
    row: AlertRowState,
    time: ShownTime,
    onOpen: () -> Unit,
    onAcknowledge: () -> Unit,
    onSilence: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val swipe = rememberSwipeToDismissBoxState(positionalThreshold = { it * SWIPE_SHARE })
    val scope = rememberCoroutineScope()
    val currentOnAcknowledge by rememberUpdatedState(onAcknowledge)
    val currentOnSilence by rememberUpdatedState(onSilence)
    val onSwiped =
        remember(swipe, scope) {
            { direction: SwipeToDismissBoxValue ->
                scope.launch { swipe.reset() }
                if (direction == SwipeToDismissBoxValue.StartToEnd) currentOnAcknowledge() else currentOnSilence()
            }
        }
    val shapes = ListItemDefaults.segmentedShapes(index = row.index, count = row.count)
    val isOpen = row.alert.state != AlertState.SILENCED
    SwipeToDismissBox(
        state = swipe,
        backgroundContent = { SwipeBackground(swipe.dismissDirection) },
        enableDismissFromStartToEnd = isOpen,
        gesturesEnabled = !row.isRunning,
        onDismiss = onSwiped,
        modifier = modifier.clip(shapes.shape),
    ) {
        val acknowledge = stringResource(R.string.alerts_acknowledge)
        val silence = stringResource(R.string.alerts_silence)
        SegmentedListItem(
            onClick = onOpen,
            shapes = shapes,
            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            leadingContent = { Mark(row) },
            trailingContent = if (isOpen) null else { -> SilencedIcon() },
            overlineContent = if (NAME_LABEL in row.shared) null else { -> Text(shownAlertName(row.alert.name)) },
            supportingContent = { Details(row, time) },
            modifier =
                Modifier.semantics {
                    customActions =
                        listOfNotNull(
                            swipeAction(acknowledge, onAcknowledge).takeIf { isOpen },
                            swipeAction(silence, onSilence),
                        )
                },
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
)

private fun swipeAction(
    label: String,
    onDo: () -> Unit,
) = CustomAccessibilityAction(label) {
    onDo()
    true
}

@Composable
private fun RowScope.SwipeBackground(direction: SwipeToDismissBoxValue) {
    val isAcknowledge = direction == SwipeToDismissBoxValue.StartToEnd
    if (direction != SwipeToDismissBoxValue.Settled) {
        val colors = MaterialTheme.colorScheme
        val color = if (isAcknowledge) colors.primaryContainer else colors.tertiaryContainer
        Row(
            horizontalArrangement =
                Arrangement
                    .spacedBy(MaterialTheme.spacing.iconGap, if (isAcknowledge) Alignment.Start else Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .background(color)
                    .padding(horizontal = MaterialTheme.spacing.cardPadding),
        ) {
            Icon(
                painter = painterResource(if (isAcknowledge) Icons.drawable.ui_done else R.drawable.alerts_silence),
                contentDescription = null,
                tint = contentColorFor(color),
            )
            Text(
                text = stringResource(if (isAcknowledge) R.string.alerts_acknowledge else R.string.alerts_silence),
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = contentColorFor(color),
            )
        }
    }
}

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
