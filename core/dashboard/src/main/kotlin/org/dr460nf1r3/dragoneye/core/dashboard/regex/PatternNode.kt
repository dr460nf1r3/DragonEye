package org.dr460nf1r3.dragoneye.core.dashboard.regex

/** A part of a pattern after it was read. */
internal sealed interface PatternNode {
    data class Sequence(
        val parts: List<PatternNode>,
    ) : PatternNode

    /** The first option that leads to a result wins. */
    data class Choice(
        val options: List<PatternNode>,
    ) : PatternNode

    data class Symbol(
        val test: SymbolTest,
    ) : PatternNode

    data class Edge(
        val test: EdgeTest,
    ) : PatternNode

    data class Group(
        val number: Int,
        val content: PatternNode,
    ) : PatternNode

    /** The text that the group with this [number] found. */
    data class Reference(
        val number: Int,
    ) : PatternNode

    /** Each round forgets what the [groups] inside of it found before. */
    data class Repeat(
        val content: PatternNode,
        val times: Times,
        val groups: IntRange,
    ) : PatternNode

    data class Look(
        val content: PatternNode,
        val isAhead: Boolean,
        val isNegative: Boolean,
    ) : PatternNode

    data class Times(
        val min: Int,
        val max: Int,
        val isGreedy: Boolean,
    )
}
