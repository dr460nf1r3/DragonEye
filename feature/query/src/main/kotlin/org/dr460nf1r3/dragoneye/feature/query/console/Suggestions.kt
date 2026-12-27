package org.dr460nf1r3.dragoneye.feature.query.console

import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.completion.CompletionList
import org.dr460nf1r3.dragoneye.core.query.completion.CompletionRequest
import org.dr460nf1r3.dragoneye.core.query.completion.PromqlCompletion

private val labelStart = Regex("""[{,]\s*(\w+)$""")
private val wordEnd = Regex("""^\w*""")

internal data class Suggestions(
    val list: CompletionList,
    /** The user asked for the list, so it also opens to say that there is nothing. */
    val isManual: Boolean,
) {
    val isVisible: Boolean get() = isManual || list.entries.isNotEmpty() || list.error != null
}

/**
 * The list for the text [after] a change, until the stack gives a new one. Null if the change is not in the word that
 * the entries replace, or if no entry fits any longer.
 */
internal fun Suggestions.narrowed(
    before: String,
    after: String,
    cursor: Int,
): Suggestions? {
    val end = list.end + after.length - before.length
    val isInWord =
        cursor in list.start..end &&
            after.startsWith(before.take(list.start)) &&
            after.endsWith(before.drop(list.end))
    if (!isInWord) return null
    val typed = after.take(cursor).drop(list.start)
    val entries = list.entries.filter { it.label.contains(typed, ignoreCase = true) }
    return if (entries.isEmpty()) null else copy(list = list.copy(end = end, entries = entries))
}

/**
 * The entries at the cursor. The rules of Grafana have no place for a label name that is half written, because its
 * editor keeps the list from before the first letter. The user can type that letter before the list arrives, so this
 * asks for the place without the word.
 */
internal suspend fun PromqlCompletion.suggest(
    profile: Profile,
    request: CompletionRequest,
): Suggestions {
    val direct = Suggestions(complete(profile, request), request.isManual)
    val word = labelStart.find(request.query.take(request.cursor))
    val start = word?.run { groups[1] }?.run { range.first }
    if (start == null || direct.list.entries.isNotEmpty() || direct.list.error != null) return direct
    val rest = request.query.drop(request.cursor).replaceFirst(wordEnd, "")
    val query = request.query.take(start) + rest
    val names = Suggestions(complete(profile, request.copy(query = query, cursor = start)), request.isManual)
    return names.narrowed(before = query, after = request.query, cursor = request.cursor) ?: direct
}
