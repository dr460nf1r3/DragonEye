package org.dr460nf1r3.dragoneye.core.query.completion

import org.dr460nf1r3.dragoneye.core.query.promql.Situation
import org.dr460nf1r3.dragoneye.core.query.promql.SituationFinder

/**
 * The part of the query that the user types now. An entry of the list replaces it.
 *
 * The editor of Grafana ends a word at a colon, a hyphen or a slash, so it writes the start of `job:up:rate5m` or of
 * `node-1` a second time. Here a word has all characters of a name, and a text in quotes is one word.
 */
internal class TypedText private constructor(
    val start: Int,
    val end: Int,
    val text: String,
) {
    companion object {
        private val name = Regex("[A-Za-z0-9_:$]+")

        fun find(
            request: CompletionRequest,
            situation: Situation,
        ): TypedText {
            val query = request.query
            val cursor = request.cursor
            return when {
                situation is Situation.LabelValues && situation.isQuoted -> inQuotes(query, cursor, quotes = 0)
                situation is Situation.LabelNames && situation.isQuoted -> inQuotes(query, cursor, quotes = 1)
                else -> word(query, cursor)
            }
        }

        private fun word(
            query: String,
            cursor: Int,
        ): TypedText {
            val words = name.findAll(query).map { it.range }
            val found = words.firstOrNull { cursor in it.first..it.last + 1 } ?: cursor until cursor
            val typed = query.substring(found.first until cursor)
            return TypedText(start = found.first, end = found.last + 1, text = typed)
        }

        // The entry for a name has its own quotes, so it also replaces those of the query.
        private fun inQuotes(
            query: String,
            cursor: Int,
            quotes: Int,
        ): TypedText {
            val literal = SituationFinder.nodeAt(query, cursor)
            val start = literal.start + 1
            return TypedText(
                start = start - quotes,
                end = literal.end - 1 + quotes,
                text = query.substring(start until cursor),
            )
        }
    }
}
