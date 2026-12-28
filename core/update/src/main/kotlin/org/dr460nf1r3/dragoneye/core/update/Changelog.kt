package org.dr460nf1r3.dragoneye.core.update

public const val CHANGELOG_LIMIT: Int = 4_000

private const val CUT = "…"
private val HEADING = Regex("""#{1,6}(?:[ \t]+(.*))?""")
private val ITEM = Regex("""[-*](?:[ \t]+(.*))?""")

private val CONTROLS_AND_DIRECTIONS = Regex("""[\p{Cc}\u200E\u200F\u202A-\u202E\u2066-\u2069]""")

/** Reads the headings and the items of Markdown. Each other mark stays in the text as it is, and thus no link works. */
public fun changelogLines(changes: String): List<ChangelogLine> =
    limitedChangelog(changes)
        .lineSequence()
        .map { it.replace(CONTROLS_AND_DIRECTIONS, "").trim() }
        .map(::lineOf)
        .filter { it.text.isNotEmpty() }
        .toList()

/** The part of the text that the app keeps. */
public fun limitedChangelog(changes: String): String {
    if (changes.length <= CHANGELOG_LIMIT) return changes
    val start = changes.take(CHANGELOG_LIMIT - CUT.length)
    return (if (start.last().isHighSurrogate()) start.dropLast(1) else start) + CUT
}

private fun lineOf(line: String): ChangelogLine {
    val heading = HEADING.matchEntire(line)
    val item = ITEM.matchEntire(line)
    return when {
        heading != null -> ChangelogLine.Heading(heading.groupValues[1])
        item != null -> ChangelogLine.Item(item.groupValues[1])
        else -> ChangelogLine.Text(line)
    }
}
