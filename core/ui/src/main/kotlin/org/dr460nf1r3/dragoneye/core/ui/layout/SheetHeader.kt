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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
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
    val line = Modifier.heightIn(min = if (onClose == null) 0.dp else BUTTON_SIZE)
    Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap), modifier = modifier) {
        mark?.let { Box(contentAlignment = Alignment.Center, modifier = line) { it() } }
        Column(Modifier.weight(1f).align(Alignment.CenterVertically)) {
            Text(
                text = title,
                style = MaterialTheme.typography.sheetTitle,
                maxLines = TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = line.wrapContentHeight().semantics { heading() },
            )
            if (!explanation.isNullOrBlank()) {
                Text(
                    text = explanation,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        action()
        onClose?.let { CloseButton(it) }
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
