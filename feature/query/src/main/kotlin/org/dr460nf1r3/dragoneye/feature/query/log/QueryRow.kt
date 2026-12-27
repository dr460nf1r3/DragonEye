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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.query.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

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
    val mode = query.query.mode
    SegmentedListItem(
        onClick = onOpen,
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = { Icon(painterResource(mode.icon), contentDescription = null) },
        supportingContent = {
            when (query) {
                is LoggedQuery.Past -> {
                    Text(stringResource(R.string.query_log_ran_at, mode.label(), query.entry.ranAt.text(zone)))
                }

                is LoggedQuery.Saved -> {
                    Column {
                        Expression(query.entry.expression)
                        Text(mode.label())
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
    Text(text, maxLines = EXPRESSION_LINES, overflow = TextOverflow.Ellipsis)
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
            painter = painterResource(R.drawable.query_log_delete),
            contentDescription = null,
            tint = colors.onErrorContainer,
        )
    }
}

private val ConsoleQuery.Mode.icon: Int
    get() =
        when (this) {
            ConsoleQuery.Mode.TABLE -> R.drawable.query_log_table
            ConsoleQuery.Mode.GRAPH -> R.drawable.query_log_graph
        }

@Composable
@ReadOnlyComposable
private fun ConsoleQuery.Mode.label(): String =
    when (this) {
        ConsoleQuery.Mode.TABLE -> stringResource(R.string.query_table)
        ConsoleQuery.Mode.GRAPH -> stringResource(R.string.query_graph)
    }

@Composable
private fun Instant.text(zone: ZoneId): String {
    val locale = LocalConfiguration.current.locales[0]
    val format =
        remember(locale) {
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)
        }
    return format.format(atZone(zone))
}
