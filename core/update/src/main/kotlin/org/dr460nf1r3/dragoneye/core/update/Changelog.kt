package org.dr460nf1r3.dragoneye.core.update

import org.dr460nf1r3.dragoneye.core.model.limited
import org.dr460nf1r3.dragoneye.core.model.serverText

public const val CHANGELOG_LIMIT: Int = 4_000

private val HEADING = Regex("""#{1,6}(?:[ \t]+(.*))?""")
private val ITEM = Regex("""[-*](?:[ \t]+(.*))?""")

/** Reads the headings and the items of Markdown. Each other mark stays in the text as it is, and thus no link works. */
public fun changelogLines(changes: String): List<ChangelogLine> =
    serverText(changes, CHANGELOG_LIMIT)
        .lineSequence()
        .map { lineOf(it.trim()) }
        .filter { it.text.isNotEmpty() }
        .toList()

/** The part of the text that the app keeps. */
public fun limitedChangelog(changes: String): String = limited(changes, CHANGELOG_LIMIT)

private fun lineOf(line: String): ChangelogLine {
    val heading = HEADING.matchEntire(line)
    val item = ITEM.matchEntire(line)
    return when {
        heading != null -> ChangelogLine.Heading(heading.groupValues[1])
        item != null -> ChangelogLine.Item(item.groupValues[1])
        else -> ChangelogLine.Text(line)
    }
}
