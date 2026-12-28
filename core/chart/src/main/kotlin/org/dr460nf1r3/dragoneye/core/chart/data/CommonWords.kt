package org.dr460nf1r3.dragoneye.core.chart.data

private val SPACES = Regex("""[ \t\r\n]+""")

/**
 * The names without the words that all of them have at the start and at the end. A name without another word would be
 * empty, so then all names stay as they are.
 * Ported from autoNameSeries in public/app/plugins/panel/xychart/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun withoutCommonWords(names: List<String>): List<String> {
    val words = names.map { it.split(SPACES) }
    val (start, end) = commonWords(words) ?: return names
    val short = words.map { it.drop(start).dropLast(end).joinToString(" ") }
    return if (short.any(String::isEmpty)) names else short
}

/**
 * The words that all names have at the start and at the end, or an empty text.
 * Ported from getCommonPrefixSuffix in public/app/plugins/panel/xychart/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun commonWordsOf(names: List<String>): String {
    val words = names.map { it.split(SPACES) }
    val (start, end) = commonWords(words) ?: return ""
    val first = words.first()
    return if (first.size == 1) "" else (first.take(start) + first.takeLast(end)).joinToString(" ")
}

// The number of equal words at the start and at the end. One name has nothing in common with another one.
private fun commonWords(names: List<List<String>>): Pair<Int, Int>? {
    val shortest = names.takeIf { it.size > 1 }?.minBy { it.size } ?: return null
    val last = shortest.asReversed()
    return names.minOf { it.equalWords(shortest) } to names.minOf { it.asReversed().equalWords(last) }
}

private fun List<String>.equalWords(other: List<String>): Int =
    zip(other).takeWhile { (one, another) -> one == another }.size
