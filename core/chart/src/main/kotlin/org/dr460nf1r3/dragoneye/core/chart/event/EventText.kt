package org.dr460nf1r3.dragoneye.core.chart.event

import android.text.Html
import android.text.style.URLSpan
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.format.hueOf
import org.dr460nf1r3.dragoneye.core.chart.format.withoutInvisibleParts
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.model.limited
import org.dr460nf1r3.dragoneye.core.model.serverText
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.alertLook

internal const val EVENT_TEXT_LIMIT: Int = 4_000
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
internal val ChartEvent.Annotation.plainText: String
    get() = textWithoutHtml ?: serverText(withoutTags(limited(text, EVENT_TEXT_LIMIT)), EVENT_TEXT_LIMIT).trim()

/** Null if a parser must read the text. */
internal val ChartEvent.Annotation.textWithoutHtml: String?
    get() = serverText(text, EVENT_TEXT_LIMIT).trim().takeUnless(TAG::containsMatchIn)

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
