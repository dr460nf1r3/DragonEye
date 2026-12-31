package org.dr460nf1r3.dragoneye.core.assistant.tool

import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.model.visibleText

private const val NOTICE_ROOM = 200
private const val LONGEST_LINE = 1_000
private const val LINE_START = 5 * LONGEST_LINE
private val MARK = Regex("<(/?(?:data|app))", RegexOption.IGNORE_CASE)

/**
 * The [text] between two marks, which the prompt explains as data. A mark inside the text is changed, so a log line
 * cannot end the data. The result has at most [limit] characters and says how much is missing.
 */
internal fun asData(
    source: String,
    text: String,
    limit: Int = AssistantLimits.RESULT_CHARACTERS,
): String {
    val start = """<data source="${withoutMarks(source).replace('"', newChar = '\'')}">""" + "\n"
    val end = "\n</data>"
    return start + cut(withoutMarks(text), limit - start.length - end.length) + end
}

/** The [text] cannot start or end a part of a message. */
internal fun withoutMarks(text: String): String = text.replace(MARK, "[$1")

private fun cut(
    text: String,
    limit: Int,
): String {
    if (text.length <= limit) return text
    val start = text.take(limit - NOTICE_ROOM)
    val lines = start.substringBeforeLast('\n', missingDelimiterValue = start)
    val missing = text.length - lines.length
    return "$lines\n[The result is cut here. $missing more characters are missing. Ask for less, for example with a " +
        "shorter period or more matchers.]"
}

/** A text of the stack in one line. Hidden signs are visible, and a long text says how much is missing. */
internal fun shortLine(text: String): String {
    val start = visibleText(text.take(LINE_START)).filterNot { it == '\r' }.lines().joinToString("\\n")
    val shown = start.take(LONGEST_LINE)
    val missing = start.length - shown.length + (text.length - LINE_START).coerceAtLeast(0)
    return if (missing > 0) "$shown… [$missing more characters]" else shown
}

/** The whole [text], which nobody cuts, because the end of a query can be the part that writes. */
internal fun wholeLine(text: String): String = visibleText(text).lines().joinToString("\\n")

internal fun labelText(labels: Map<String, String>): String =
    labels.entries.joinToString(prefix = "{", postfix = "}") { (name, value) -> "$name=\"${shortLine(value)}\"" }
