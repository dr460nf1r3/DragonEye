package org.dr460nf1r3.dragoneye.core.ui.label

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

// The height of a chip of Material.
private val CHIP_HEIGHT = 32.dp

/** A label, a matcher or a tag. It is grey if it only informs, and has the colour of a chosen chip with [onClick]. */
@Composable
public fun Pill(
    text: PillText,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val inPill = Modifier.padding(horizontal = MaterialTheme.spacing.chipPadding)
    if (onClick == null) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = pillShape(),
            modifier = modifier,
        ) { PillLine(text, inPill) }
    } else {
        ActivePill(onClick, modifier) { PillLine(text, inPill) }
    }
}

@Composable
internal fun ActivePill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = pillShape(),
        modifier = modifier.semantics { role = Role.Button },
        content = content,
    )
}

@Composable
internal fun PillLine(
    text: PillText,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text =
            buildAnnotatedString {
                append(text.name)
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text.value) }
            },
        style = MaterialTheme.typography.labelLarge,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .heightIn(min = CHIP_HEIGHT)
                .wrapContentHeight()
                .padding(vertical = MaterialTheme.spacing.lineGap),
    )
}

/**
 * The ends of one line are round, also with a large font. An element with several lines keeps this radius, because
 * larger corners would cut its text.
 *
 * Android enlarges a small text more than a large one. Compose keeps the ratio of the line to its text, so the height
 * of the line follows the size of the text.
 */
@Composable
@ReadOnlyComposable
internal fun pillShape(): Shape {
    val style = MaterialTheme.typography.labelLarge
    val line = with(LocalDensity.current) { style.fontSize.toDp() } * (style.lineHeight.value / style.fontSize.value)
    return RoundedCornerShape((line + MaterialTheme.spacing.lineGap * 2).coerceAtLeast(CHIP_HEIGHT) / 2)
}
