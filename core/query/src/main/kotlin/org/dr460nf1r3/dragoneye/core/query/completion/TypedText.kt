package org.dr460nf1r3.dragoneye.core.query.completion

import org.dr460nf1r3.dragoneye.core.query.promql.Situation
import org.dr460nf1r3.dragoneye.core.query.promql.SituationFinder

private val name = Regex("[A-Za-z0-9_:$]+")

/**
 * The part of the query that the user types now. An entry of the list replaces it.
 *
 * The editor of Grafana ends a word at a colon, a hyphen or a slash, so it writes the start of `job:up:rate5m` or of
 * `node-1` a second time. Here a word has all characters of a name, and a text in quotes is one word.
 */
internal data class TypedText(
    val start: Int,
    val end: Int,
    val text: String,
)

internal fun wordAt(request: CompletionRequest): TypedText {
    val cursor = request.cursor
    val words = name.findAll(request.query).map { it.range }
    val found = words.firstOrNull { cursor in it.first..it.last + 1 } ?: cursor until cursor
    return typedIn(request, start = found.first, end = found.last + 1)
}

/** The text in the string from [start] to [end]. An entry with quotes of its own replaces the ones of the query. */
internal fun stringAt(
    request: CompletionRequest,
    start: Int,
    end: Int,
    hasOwnQuotes: Boolean,
): TypedText {
    val quotes = if (hasOwnQuotes) 1 else 0
    return TypedText(
        start = start + 1 - quotes,
        end = end - 1 + quotes,
        text = request.query.substring(start + 1 until request.cursor),
    )
}

/** The text before the cursor decides which entries fit. */
internal fun typedIn(
    request: CompletionRequest,
    start: Int,
    end: Int,
): TypedText = TypedText(start = start, end = end, text = request.query.substring(start until request.cursor))

internal fun typedText(
    request: CompletionRequest,
    situation: Situation,
): TypedText {
    val isName = situation is Situation.LabelNames && situation.isQuoted
    val isValue = situation is Situation.LabelValues && situation.isQuoted
    return if (isName || isValue) {
        val literal = SituationFinder.nodeAt(request.query, request.cursor)
        stringAt(request = request, start = literal.start, end = literal.end, hasOwnQuotes = isName)
    } else {
        wordAt(request)
    }
}
