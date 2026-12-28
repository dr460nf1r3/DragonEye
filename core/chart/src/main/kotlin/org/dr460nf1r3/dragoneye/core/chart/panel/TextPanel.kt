package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import org.dr460nf1r3.dragoneye.core.chart.format.markdownToHtml
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Text.Format
import org.dr460nf1r3.dragoneye.core.ui.address.confirmedOpener

// The parser removes the tags but keeps what is in them.
private val INVISIBLE =
    Regex(
        """<(script|style|iframe)(?![A-Za-z0-9_]).*?(</\1>|$)""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
private val WEB_ADDRESS = Regex("^https?://.+", RegexOption.IGNORE_CASE)

/** The text of a dashboard comes from a server, so it cannot run scripts or open anything but web pages. */
@Composable
internal fun TextPanel(
    content: String,
    format: Format,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val scroll = if (constraints.hasBoundedHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier
        if (format == Format.CODE) {
            CodeText(content, scroll)
        } else {
            FormattedText(if (format == Format.MARKDOWN) markdownToHtml(content) else content, scroll)
        }
    }
}

// Long lines of code scroll, because a break would change their meaning.
@Composable
private fun CodeText(
    code: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = code,
        color = MaterialTheme.colorScheme.onSurface,
        fontFamily = FontFamily.Monospace,
        style = MaterialTheme.typography.bodyMedium,
        softWrap = false,
        modifier = modifier.horizontalScroll(rememberScrollState()),
    )
}

@Composable
private fun FormattedText(
    html: String,
    modifier: Modifier = Modifier,
) {
    val link = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
    val openPage by rememberUpdatedState(confirmedOpener())
    Text(
        text = remember(html, link) { annotated(html, link) { openPage(it) } },
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier,
    )
}

private fun annotated(
    html: String,
    link: SpanStyle,
    onOpenPage: (String) -> Unit,
): AnnotatedString {
    val text =
        AnnotatedString.fromHtml(
            htmlString = html.replace(INVISIBLE, ""),
            linkStyles = TextLinkStyles(style = link),
            linkInteractionListener = { annotation ->
                (annotation as? LinkAnnotation.Url)?.url?.takeIf(WEB_ADDRESS::matches)?.let(onOpenPage)
            },
        )
    return text.subSequence(startIndex = 0, endIndex = text.text.trimEnd().length)
}
