package org.dr460nf1r3.dragoneye.core.lezer

private const val SLOTS = 6

/**
 * A language, made from the tables of the generator of Lezer.
 * Ported from `src/parse.ts` of `@lezer/lr` 1.4.10 (MIT).
 */
public class Grammar(
    tables: Tables,
    /** Changes the token of a word that has a meaning of its own, in the order in which they are tried. */
    internal val specializers: List<Specializer>,
) {
    internal val nodeNames: List<String> = tables.nodeNames.split(" ")
    internal val minRepeatTerm: Int = nodeNames.size
    internal val maxNode: Int = minRepeatTerm + tables.repeatNodeCount - 1
    internal val eofTerm: Int = maxNode + 1
    internal val topTerm: Int = tables.topTerm
    internal val word: Int = nodeNames.indexOf(tables.wordNode)
    internal val tokenGroups: IntRange = 0 until tables.tokenGroups
    internal val tokens: IntArray = decodeTable(tables.tokenData)
    internal val actions = ActionTable(decodeTable(tables.stateData))
    private val states = decodeTable(tables.states)
    private val goto = GotoTable(decodeTable(tables.goto))

    /** A text with errors also gives a tree, in which the places with an error have a node of their own. */
    public fun parse(text: String): SyntaxNode = Parse(this, text).tree()

    internal fun slot(
        state: Int,
        slot: Slot,
    ): Int = states[state * SLOTS + slot.ordinal]

    internal fun hasFlag(
        state: Int,
        flag: StateFlag,
    ): Boolean = slot(state, Slot.FLAGS) and flag.bit != 0

    internal fun canReduce(
        state: Int,
        term: Int,
    ): Boolean = goto.find(state = state, term = term, isLoose = false) != null

    /** The state after a reduction to [term]. A broken text can lead to a state without one, which gets another one. */
    internal fun goto(
        state: Int,
        term: Int,
    ): Int = checkNotNull(goto.find(state = state, term = term, isLoose = true)) { "No state is after the term $term" }

    /** The action of the [state] for the [terminal], or null. */
    internal fun actionFor(
        state: Int,
        terminal: Int,
    ): Int? =
        listOf(Slot.ACTIONS, Slot.SKIP).firstNotNullOfOrNull { slot ->
            val start = slot(state, slot)
            actions.entries(start).firstOrNull { it.term == terminal || it.term == ERROR }?.action
                ?: actions.defaultAction(start)
        }

    /** The reduction of the [state] for each token, or null if the token decides. */
    internal fun reductionOf(state: Int): Int? = slot(state, Slot.DEFAULT_REDUCE).takeIf { it != 0 }

    internal fun allActions(state: Int): Sequence<Int> =
        sequence {
            reductionOf(state)?.let { yield(it) }
            actions.entries(slot(state, Slot.ACTIONS)).forEach { yield(it.action) }
        }

    /** The states that a token leads to from the [state]. */
    internal fun nextStates(state: Int): List<Int> =
        actions
            .entries(slot(state, Slot.ACTIONS))
            .filterNot { it.action.isReduction }
            .map { it.action.value }
            .distinct()
            .toList()

    internal enum class Slot { FLAGS, ACTIONS, SKIP, TOKENIZERS, DEFAULT_REDUCE, FORCED_REDUCE }

    internal enum class StateFlag(
        val bit: Int,
    ) {
        SKIPPED(bit = 1),
        ACCEPTING(bit = 2),
    }

    /**
     * The values of the object that the generator writes. A term with a name is a node, and its number is the place of
     * its name.
     */
    public data class Tables(
        val nodeNames: String,
        val repeatNodeCount: Int,
        val topTerm: Int,
        val wordNode: String,
        val tokenGroups: Int,
        val states: String,
        val stateData: String,
        val goto: String,
        val tokenData: String,
    )
}
