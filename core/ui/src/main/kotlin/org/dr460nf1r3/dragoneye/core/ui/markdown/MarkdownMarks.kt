package org.dr460nf1r3.dragoneye.core.ui.markdown

/**
 * The marks of the [kinds] in a [text] from its start to its end. If two start at the same place, the first kind
 * counts. The time only grows with the length of the text, because a model or a dashboard can have any text. A regular
 * expression would read the rest of a line again for each mark without an end.
 */
public fun marksIn(
    text: String,
    kinds: List<MarkdownMark.Kind> = MarkdownMark.Kind.entries,
): Sequence<MarkdownMark> =
    sequence {
        val finders = kinds.flatMap { it.findersIn(text) }
        val next = finders.map { it.next(0) }.toMutableList()
        while (true) {
            val first = next.filterNotNull().minByOrNull { it.start } ?: break
            yield(first)
            finders.forEachIndexed { index, finder ->
                if (next[index].let { it != null && it.start < first.end }) next[index] = finder.next(first.end)
            }
        }
    }

/** The [text] with each mark of the [kind] as [transform] gives it, and the parts between them as [others] does. */
public fun replaceMarks(
    text: String,
    kind: MarkdownMark.Kind,
    others: (String) -> String = { it },
    transform: (MarkdownMark) -> String,
): String =
    buildString {
        var end = 0
        marksIn(text, listOf(kind)).forEach { mark ->
            append(others(text.substring(startIndex = end, endIndex = mark.start)))
            append(transform(mark))
            end = mark.end
        }
        append(others(text.substring(end)))
    }

private fun MarkdownMark.Kind.findersIn(text: String): List<MarkFinder> =
    when (this) {
        MarkdownMark.Kind.CODE -> listOf(codeFinder(text))
        MarkdownMark.Kind.LINK -> listOf(linkFinder(text))
        MarkdownMark.Kind.BOLD -> listOf("**", "__").map { emphasisFinder(text, this, sign = it) }
        MarkdownMark.Kind.ITALIC -> listOf("*", "_").map { emphasisFinder(text, this, sign = it) }
    }
