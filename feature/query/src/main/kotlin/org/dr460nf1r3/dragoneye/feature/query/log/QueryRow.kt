package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.model.visibleQuery
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.query.R
import java.time.ZoneId
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private const val EXPRESSION_LINES = 4

/** A swipe to the start deletes the query. TalkBack has an action for it. The row comes back after a [refusal]. */
@Composable
internal fun QueryRow(
    query: LoggedQuery,
    refusal: Refusal?,
    zone: ZoneId,
    shapes: ListItemShapes,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val swipe = rememberFreshSwipe()
    LaunchedEffect(refusal) { if (refusal != null) swipe.reset() }
    val delete = {
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        onDelete()
    }
    SwipeToDismissBox(
        state = swipe,
        backgroundContent = {
            if (swipe.dismissDirection != SwipeToDismissBoxValue.Settled) DeleteBackground(shapes.shape)
        },
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        onDismiss = { delete() },
    ) {
        QueryItem(query = query, zone = zone, shapes = shapes, onOpen = onOpen, onDelete = delete)
    }
}

// Not saved, because an undo would then bring the row back as one that is already swiped away.
@Composable
private fun rememberFreshSwipe(): SwipeToDismissBoxState {
    val threshold = SwipeToDismissBoxDefaults.positionalThreshold
    return remember { SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, threshold) }
}

@Composable
private fun QueryItem(
    query: LoggedQuery,
    zone: ZoneId,
    shapes: ListItemShapes,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val deleteLabel = stringResource(R.string.query_log_delete)
    SegmentedListItem(
        onClick = onOpen,
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = { Icon(painterResource(query.icon), contentDescription = null) },
        supportingContent = {
            when (query) {
                is LoggedQuery.Past -> {
                    Text(
                        stringResource(
                            R.string.query_log_ran_at,
                            query.view(),
                            timeText(zone).moment(query.entry.ranAt),
                        ),
                    )
                }

                is LoggedQuery.Saved -> {
                    Column {
                        Expression(query.entry.expression)
                        Text(query.view())
                    }
                }
            }
        },
        modifier =
            Modifier.semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(deleteLabel) {
                            onDelete()
                            true
                        },
                    )
            },
    ) {
        when (query) {
            is LoggedQuery.Past -> Expression(query.entry.expression)
            is LoggedQuery.Saved -> Text(query.entry.name, style = MaterialTheme.typography.titleMediumEmphasized)
        }
    }
}

@Composable
private fun Expression(text: String) {
    Text(remember(text) { visibleQuery(text) }, maxLines = EXPRESSION_LINES, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun DeleteBackground(shape: Shape) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier =
            Modifier
                .fillMaxSize()
                .background(colors.errorContainer, shape)
                .padding(end = MaterialTheme.spacing.cardPadding),
    ) {
        Icon(
            painter = painterResource(Icons.drawable.ui_delete),
            contentDescription = null,
            tint = colors.onErrorContainer,
        )
    }
}

private val LoggedQuery.icon: Int
    get() =
        when (mode) {
            ConsoleQuery.Mode.TABLE -> R.drawable.query_log_table
            ConsoleQuery.Mode.GRAPH -> R.drawable.query_log_graph
            null -> Icons.drawable.ui_log
        }

// How the query shows its result.
@Composable
@ReadOnlyComposable
private fun LoggedQuery.view(): String =
    when (mode) {
        ConsoleQuery.Mode.TABLE -> stringResource(R.string.query_table)
        ConsoleQuery.Mode.GRAPH -> stringResource(R.string.query_graph)
        null -> stringResource(R.string.query_logs)
    }
