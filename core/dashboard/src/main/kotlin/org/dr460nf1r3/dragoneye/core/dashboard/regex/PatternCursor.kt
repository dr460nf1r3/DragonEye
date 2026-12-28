package org.dr460nf1r3.dragoneye.core.dashboard.regex

internal class PatternCursor(
    private val pattern: String,
) {
    var position: Int = 0
        private set

    val isAtEnd: Boolean get() = position == pattern.length

    fun peek(offset: Int = 0): Char? = pattern.getOrNull(position + offset)

    fun next(): Char = pattern.getOrNull(position++) ?: throw PatternProblem()

    fun skip(text: String): Boolean = pattern.startsWith(text, position).also { if (it) position += text.length }

    fun skip(expression: Regex): MatchResult? =
        expression.matchAt(pattern, position)?.also { position = it.range.last + 1 }

    /** The [value] of the next sign, which is read with this. */
    fun <T> skipTo(value: T): T {
        next()
        return value
    }

    fun ahead(expression: Regex): String? = expression.matchAt(pattern, position)?.value

    fun nameAhead(): String = pattern.nameFrom(position)
}
