package org.dr460nf1r3.dragoneye.core.logs.line

private const val NAME_CHARACTERS = "_.-/@"

/** Reads the pairs `name=value` of a line and skips the words between them. */
internal class LogfmtReader(
    private val line: String,
) {
    private var at = 0

    fun fields(): List<LineField> =
        buildList {
            while (hasWord()) {
                val name = name()
                if (name == null) word() else add(LineField(name = name, value = text() ?: word()))
            }
        }

    private fun hasWord(): Boolean {
        at = nextIndex { !it.isWhitespace() }
        return at < line.length
    }

    private fun name(): String? {
        val end = nextIndex { !it.isLetterOrDigit() && it !in NAME_CHARACTERS }
        val isName = (line[at].isLetter() || line[at] == '_') && line.getOrNull(end) == '='
        return if (isName) line.substring(startIndex = at, endIndex = end).also { at = end + 1 } else null
    }

    private fun word(): String {
        val start = at
        at = nextIndex { it.isWhitespace() }
        return line.substring(startIndex = start, endIndex = at)
    }

    // Null without quotes, and also when the second quote is missing.
    private fun text(): String? {
        val end = if (line.getOrNull(at) == '"') endOfText() else null
        if (end == null) return null
        val text = line.substring(startIndex = at + 1, endIndex = end)
        at = end + 1
        return unescaped(text)
    }

    private fun endOfText(): Int? {
        var index = at + 1
        while (index < line.length && line[index] != '"') index += if (line[index] == '\\') 2 else 1
        return index.takeIf { it < line.length }
    }

    private fun nextIndex(isEnd: (Char) -> Boolean): Int {
        var index = at
        while (index < line.length && !isEnd(line[index])) index++
        return index
    }
}
