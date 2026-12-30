package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.model.visibleQuery
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.choice.SwipeAction
import org.dr460nf1r3.dragoneye.core.ui.choice.SwipeRow
import org.dr460nf1r3.dragoneye.core.ui.choice.rememberSwipeState
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.feature.query.console.label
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
    val swipe = rememberSwipeState()
    LaunchedEffect(refusal) { if (refusal != null) swipe.reset() }
    val delete = {
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        onDelete()
    }
    SwipeRow(
        shape = shapes.shape,
        toStart =
            SwipeAction(
                label = stringResource(R.string.query_log_delete),
                icon = Icons.drawable.ui_delete,
                container = MaterialTheme.colorScheme.errorContainer,
                onSwipe = delete,
            ),
        toEnd = null,
        state = swipe,
        modifier = modifier,
    ) { rowModifier ->
        QueryItem(query = query, zone = zone, shapes = shapes, onOpen = onOpen, modifier = rowModifier)
    }
}

@Composable
private fun QueryItem(
    query: LoggedQuery,
    zone: ZoneId,
    shapes: ListItemShapes,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListRow(
        onClick = onOpen,
        shapes = shapes,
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
        modifier = modifier,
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

private val LoggedQuery.icon: Int
    get() =
        when (mode) {
            ConsoleQuery.Mode.TABLE -> R.drawable.query_log_table
            ConsoleQuery.Mode.GRAPH -> R.drawable.query_log_graph
            null -> Icons.drawable.ui_log
        }

// How the query shows its result. A query for lines can only be LogQL.
@Composable
@ReadOnlyComposable
private fun LoggedQuery.view(): String {
    val mode = mode ?: return stringResource(R.string.query_logs)
    val view = stringResource(mode.label)
    return if (language == QueryLanguage.LOGQL) "$view · ${stringResource(R.string.query_logql)}" else view
}
