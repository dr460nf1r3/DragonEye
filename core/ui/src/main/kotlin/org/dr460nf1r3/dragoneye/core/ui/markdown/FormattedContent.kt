package org.dr460nf1r3.dragoneye.core.ui.markdown

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.address.addressOpener
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val BULLET = "•"

/**
 * Draws a [text] from outside. A link opens only after a confirmation. The [codeAction] is below each complete block
 * of code, for example a button that opens a query.
 */
@Composable
public fun FormattedContent(
    text: FormattedText,
    modifier: Modifier = Modifier,
    codeAction: @Composable (CodeText) -> Unit = {},
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap), modifier = modifier) {
        text.parts.forEach { part -> Part(part, codeAction) }
    }
}

@Composable
private fun Part(
    part: TextPart,
    codeAction: @Composable (CodeText) -> Unit,
) {
    when (part) {
        is TextPart.Heading -> {
            MarkedLine(
                text = part.text,
                style = MaterialTheme.typography.titleMediumEmphasized,
                modifier = Modifier.semantics { heading() },
            )
        }

        is TextPart.Paragraph -> {
            MarkedLine(part.text)
        }

        is TextPart.Listing -> {
            Listing(part)
        }

        is TextPart.Code -> {
            CodeBlock(part, action = codeAction)
        }

        is TextPart.Table -> {
            TextTable(part)
        }

        is TextPart.Missing -> {
            Text(
                text = pluralStringResource(id = part.what.words, count = part.count, part.count),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private val TextPart.Missing.What.words: Int
    get() =
        when (this) {
            TextPart.Missing.What.LINES -> R.plurals.ui_text_lines_missing
            TextPart.Missing.What.ITEMS -> R.plurals.ui_text_items_missing
            TextPart.Missing.What.ROWS -> R.plurals.ui_text_rows_missing
            TextPart.Missing.What.COLUMNS -> R.plurals.ui_text_columns_missing
        }

@Composable
internal fun MarkedLine(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    val link = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
    val opener = addressOpener()
    Text(text = remember(text, link, opener) { text.withLinks(link, opener) }, style = style, modifier = modifier)
}

@Composable
private fun Listing(
    listing: TextPart.Listing,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.lineGap), modifier = modifier) {
        listing.items.forEach { item ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.iconGap),
                modifier = Modifier.padding(start = spacing.cardPadding * item.depth),
            ) {
                Text(
                    text = item.number?.let { "$it." } ?: BULLET,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = if (item.number == null) Modifier.semantics { hideFromAccessibility() } else Modifier,
                )
                MarkedLine(item.text, Modifier.weight(1f))
            }
        }
    }
}

// Long lines of code scroll, because a break would change their meaning.
@Composable
private fun CodeBlock(
    part: TextPart.Code,
    modifier: Modifier = Modifier,
    action: @Composable (CodeText) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = part.code.text,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodyMedium,
                softWrap = false,
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(MaterialTheme.spacing.cardPadding),
            )
        }
        if (part.isComplete) action(part.code)
    }
}

@PreviewLightDark
@Composable
private fun FormattedContentPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        Surface { SampleText(Modifier.padding(MaterialTheme.spacing.screenMargin)) }
    }
}
