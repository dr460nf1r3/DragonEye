package org.dr460nf1r3.dragoneye.core.logs.line

import org.dr460nf1r3.dragoneye.core.logs.LogLine

/** A line with a [key] for a list. The key is a text, because Android can only store such a key. */
public data class KeyedLine(
    val key: String,
    val line: LogLine,
)

/**
 * Gives each line a key that no other line has. Lines can be equal, so a number at the end counts the lines with the
 * same time and content. The key stays when the list gets an older page at its end or lines with a newer time.
 */
public fun List<LogLine>.withKeys(): List<KeyedLine> {
    val counts = mutableMapOf<String, Int>()
    return map { line ->
        val content = "${line.time.epochSecond}.${line.time.nano}-${line.hashCode()}"
        val count = counts.getOrDefault(content, 0)
        counts[content] = count + 1
        KeyedLine(key = "$content#$count", line = line)
    }
}
