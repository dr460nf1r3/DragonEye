package org.dr460nf1r3.dragoneye.core.chart.event

import android.text.Html
import android.text.style.URLSpan
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.format.hueOf
import org.dr460nf1r3.dragoneye.core.chart.format.withoutInvisibleParts
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.alertLook

private val TAG = Regex("</?[a-zA-Z][^>]*>")

/** The colour tells the annotations of two queries apart, as it does for two series, and has no meaning. */
internal val ChartEvent.Annotation.chartColor: ChartColor
    get() = hueOf(color)?.let(ChartColor::Hue) ?: ChartColor.Meaning(Severity.NEUTRAL)

internal val ChartEvent.markColor: ChartColor
    get() =
        when (this) {
            is ChartEvent.Annotation -> chartColor
            is ChartEvent.AlertState -> ChartColor.Meaning(alertLook(severity))
        }

/**
 * The text of an annotation without its HTML. A link has its address behind it, because its text can name another one
 * than it opens.
 */
public val ChartEvent.Annotation.plainText: String
    get() = if (TAG.containsMatchIn(text)) withoutTags(text) else text.trim()

private fun withoutTags(html: String): String {
    val source = html.withoutInvisibleParts().replace(oldValue = "\n", newValue = "<br>")
    val spanned = Html.fromHtml(source, Html.FROM_HTML_MODE_COMPACT)
    val text = StringBuilder(spanned)
    spanned.getSpans(0, spanned.length, URLSpan::class.java).sortedByDescending(spanned::getSpanEnd).forEach { link ->
        val shown = spanned.substring(spanned.getSpanStart(link) until spanned.getSpanEnd(link))
        if (shown != link.url) text.insert(spanned.getSpanEnd(link), " (${link.url})")
    }
    return text.toString().trim()
}

/** One line that names an event: the title of an annotation, or else its text or its tags, or the name of an alert. */
@Composable
@ReadOnlyComposable
public fun ChartEvent.name(): String =
    when (this) {
        is ChartEvent.Annotation -> {
            listOf(title.orEmpty(), plainText.lineSequence().first(), tags.joinToString())
                .firstOrNull { it.isNotBlank() }
                ?: stringResource(R.string.chart_annotation)
        }

        is ChartEvent.AlertState -> {
            stringResource(if (isFiring) R.string.chart_firing else R.string.chart_pending, name)
        }
    }
