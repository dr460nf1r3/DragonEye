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
private const val TAG_NAMES =
    "a|abbr|address|article|b|big|blockquote|br|center|cite|code|dd|del|details|dfn|div|dl|dt|em|font|footer|h[1-6]|" +
        "header|hr|i|iframe|img|ins|kbd|li|main|mark|nav|ol|p|pre|q|s|samp|script|section|small|span|strike|strong|" +
        "style|sub|summary|sup|table|tbody|td|tfoot|th|thead|tr|tt|u|ul|var"

// A comparison such as "<b and c>" also starts with the name of a tag, but its words have no value.
private const val TAG_REST = """/?(?:$TAG_NAMES)(?:[ \t\n][^<>]*=[^<>]*)?[ \t\n]*/?>"""
private val TAG = Regex("<$TAG_REST", RegexOption.IGNORE_CASE)
private val OTHER_BRACKET = Regex("<(?!$TAG_REST|!--)", RegexOption.IGNORE_CASE)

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
    val source =
        html
            .withoutInvisibleParts()
            .replace(OTHER_BRACKET, "&lt;")
            .replace(oldValue = "\n", newValue = "<br>")
    val spanned = Html.fromHtml(source, Html.FROM_HTML_MODE_COMPACT)
    val text = StringBuilder(spanned)
    spanned.getSpans(0, spanned.length, URLSpan::class.java).sortedByDescending(spanned::getSpanEnd).forEach { link ->
        val shown = spanned.substring(spanned.getSpanStart(link) until spanned.getSpanEnd(link))
        if (shown != link.url) text.insert(spanned.getSpanEnd(link), " (${link.url})")
    }
    return text.toString().trim()
}
