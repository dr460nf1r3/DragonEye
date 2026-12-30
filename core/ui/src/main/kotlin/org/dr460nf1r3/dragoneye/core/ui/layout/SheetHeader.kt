package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.theme.sheetTitle
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

// The rest of a title is less important than the space for the content.
private const val TITLE_LINES = 4
private val BUTTON_SIZE = 40.dp

/**
 * The title of a page with the button that closes its sheet. The first line of a long title stays next to the button.
 * A null [onClose] is for a page in a pane, which has no button.
 */
@Composable
internal fun SheetHeader(
    title: String,
    onClose: (() -> Unit)?,
    explanation: String?,
    modifier: Modifier = Modifier,
    mark: (@Composable () -> Unit)? = null,
    action: @Composable () -> Unit = {},
) {
    val line = Modifier.firstLine(isNextToButton = onClose != null)
    Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap), modifier = modifier) {
        mark?.let { Box(contentAlignment = Alignment.Center, modifier = line) { it() } }
        TitleWithAction(
            title = { TitleLines(title, explanation, isNextToButton = onClose != null) },
            action = action,
            modifier = Modifier.weight(1f).align(Alignment.CenterVertically),
        )
        onClose?.let { CloseButton(it) }
    }
}

private fun Modifier.firstLine(isNextToButton: Boolean): Modifier =
    heightIn(min = if (isNextToButton) BUTTON_SIZE else 0.dp)

@Composable
private fun TitleLines(
    title: String,
    explanation: String?,
    isNextToButton: Boolean,
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.sheetTitle,
            maxLines = TITLE_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.firstLine(isNextToButton).wrapContentHeight().semantics { heading() },
        )
        if (!explanation.isNullOrBlank()) {
            Text(
                text = explanation,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

// With a large font the action can leave too little space for a word of the title, which would then break in the
// middle. The action is below the title in this case, unless the word is too long for the whole line too.
@Composable
private fun TitleWithAction(
    title: @Composable () -> Unit,
    action: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val space = MaterialTheme.spacing.markGap
    Layout(contents = listOf(title, action), modifier = modifier) { (titles, actions), constraints ->
        val button = actions.firstOrNull()?.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val taken = button?.let { it.width + space.roundToPx() } ?: 0
        val line = constraints.maxWidth
        val word = titles.first().minIntrinsicWidth(Constraints.Infinity)
        val isBelow = word > line - taken && word <= line
        val text =
            titles.first().measure(Constraints.fixedWidth(if (isBelow) line else (line - taken).coerceAtLeast(0)))
        val height = button?.height ?: 0
        layout(width = line, height = if (isBelow) text.height + height else text.height.coerceAtLeast(height)) {
            val y = if (isBelow) 0 else (height - text.height).coerceAtLeast(0) / 2
            text.placeRelative(x = 0, y = y)
            button?.placeRelative(x = line - button.width, y = if (isBelow) text.height else 0)
        }
    }
}

@Composable
private fun CloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalIconButton(
        onClick = onClick,
        colors =
            IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        modifier = modifier,
    ) {
        Icon(painterResource(R.drawable.ui_clear), stringResource(R.string.ui_close))
    }
}
