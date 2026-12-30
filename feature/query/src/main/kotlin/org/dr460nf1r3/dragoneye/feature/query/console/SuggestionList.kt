package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.visibleName
import org.dr460nf1r3.dragoneye.core.model.visibleQuery
import org.dr460nf1r3.dragoneye.core.model.visibleStart
import org.dr460nf1r3.dragoneye.core.query.completion.Completion
import org.dr460nf1r3.dragoneye.core.query.completion.CompletionList
import org.dr460nf1r3.dragoneye.core.ui.layout.StayAtTop
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.feature.query.listing.uniqueIds

private val MAX_WIDTH = 480.dp
private val MAX_HEIGHT = 320.dp

@Composable
internal fun SuggestionList(
    list: CompletionList,
    chosen: Int,
    onTake: (Completion) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(R.string.console_suggestions)
    val scroll = rememberLazyListState()
    val ids = remember(list) { list.entries.uniqueIds { "${it.kind} ${it.insertion}" } }
    StayAtTop(scroll, ids.firstOrNull())
    LaunchedEffect(scroll, chosen) { if (chosen >= 0) scroll.scrollToItem(chosen) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.medium,
        shadowElevation = 6.dp,
        modifier =
            modifier
                .widthIn(max = MAX_WIDTH)
                .fillMaxWidth()
                .heightIn(max = MAX_HEIGHT)
                .semantics { paneTitle = title },
    ) {
        Column {
            list.error?.let { MissingNames(it) }
            if (list.entries.isEmpty() && list.error == null) {
                Text(
                    stringResource(R.string.console_no_suggestions),
                    Modifier.padding(MaterialTheme.spacing.cardPadding),
                )
            }
            LazyColumn(state = scroll, contentPadding = PaddingValues(vertical = MaterialTheme.spacing.lineGap)) {
                itemsIndexed(list.entries, key = { index, _ -> ids[index] }) { index, entry ->
                    SuggestionRow(entry = entry, isChosen = index == chosen, onTake = { onTake(entry) })
                }
            }
        }
    }
}

@Composable
private fun MissingNames(error: StackError) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier.padding(
                horizontal = MaterialTheme.spacing.cardPadding,
                vertical = MaterialTheme.spacing.itemGap,
            ),
    ) {
        StatusMark(error.severity, contentDescription = null, size = 16.dp)
        Text(
            text = stringResource(R.string.console_names_missing, error.message().title),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SuggestionRow(
    entry: Completion,
    isChosen: Boolean,
    onTake: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .selectable(selected = isChosen, onClick = onTake)
                .heightIn(min = 48.dp)
                .padding(
                    horizontal = MaterialTheme.spacing.cardPadding,
                    vertical = MaterialTheme.spacing.lineGap,
                ),
    ) {
        KindMark(entry.kind)
        Column(Modifier.weight(1f)) {
            Text(
                text = remember(entry) { entry.shownLabel() },
                style = MaterialTheme.typography.bodyMediumEmphasized.copy(fontFamily = FontFamily.Monospace),
                color = if (isChosen) colors.primary else Color.Unspecified,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val explanation = remember(entry) { entry.explanation() }
            if (explanation.isNotEmpty()) {
                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun Completion.shownLabel(): String =
    if (kind == Completion.Kind.HISTORY) visibleQuery(label) else visibleName(label)

private fun Completion.explanation(): String =
    visibleStart(listOf(detail, documentation).filter { it.isNotBlank() }.joinToString(" · "))

@Composable
private fun KindMark(kind: Completion.Kind) {
    val look = kind.look()
    Surface(color = look.container, contentColor = look.content, shape = look.shape) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.kindSize(stringResource(look.label))) {
            Text(look.letter, style = MaterialTheme.typography.labelMediumEmphasized)
        }
    }
}
