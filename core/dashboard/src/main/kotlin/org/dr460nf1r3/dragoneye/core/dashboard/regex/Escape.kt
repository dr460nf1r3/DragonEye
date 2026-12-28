package org.dr460nf1r3.dragoneye.core.dashboard.regex

/** What a backslash and the signs after it mean. */
internal sealed interface Escape {
    data class Border(
        val isInverted: Boolean,
    ) : Escape

    data class Group(
        val number: Int,
    ) : Escape

    data class Set(
        val symbols: SymbolSet,
    ) : Escape
}
