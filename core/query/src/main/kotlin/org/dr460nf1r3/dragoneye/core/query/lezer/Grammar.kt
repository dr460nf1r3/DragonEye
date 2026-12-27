package org.dr460nf1r3.dragoneye.core.query.lezer

private const val SLOTS = 6

/** Reads the tables of a grammar. Ported from `src/parse.ts` of `@lezer/lr` 1.4.10 (MIT). */
internal class Grammar(
    tables: Tables,
    /** Changes the token of a word that has a meaning of its own, in the order in which they are tried. */
    val specializers: List<Specializer>,
) {
    val nodeNames: List<String> = tables.nodeNames.split(" ")
    val minRepeatTerm: Int = nodeNames.size
    val maxNode: Int = minRepeatTerm + tables.repeatNodeCount - 1
    val eofTerm: Int = maxNode + 1
    val topTerm: Int = tables.topTerm
    val word: Int = nodeNames.indexOf(tables.wordNode)
    val tokenGroups: IntRange = 0 until tables.tokenGroups
    val tokens: IntArray = decodeTable(tables.tokenData)
    val actions = ActionTable(decodeTable(tables.stateData))
    private val states = decodeTable(tables.states)
    private val goto = GotoTable(decodeTable(tables.goto))

    fun slot(
        state: Int,
        slot: Slot,
    ): Int = states[state * SLOTS + slot.ordinal]

    fun hasFlag(
        state: Int,
        flag: StateFlag,
    ): Boolean = slot(state, Slot.FLAGS) and flag.bit != 0

    fun canReduce(
        state: Int,
        term: Int,
    ): Boolean = goto.find(state = state, term = term, isLoose = false) != null

    /** The state after a reduction to [term]. A broken text can lead to a state without one, which gets another one. */
    fun goto(
        state: Int,
        term: Int,
    ): Int = checkNotNull(goto.find(state = state, term = term, isLoose = true)) { "No state is after the term $term" }

    /** The action of the [state] for the [terminal], or null. */
    fun actionFor(
        state: Int,
        terminal: Int,
    ): Int? =
        listOf(Slot.ACTIONS, Slot.SKIP).firstNotNullOfOrNull { slot ->
            val start = slot(state, slot)
            actions.entries(start).firstOrNull { it.term == terminal || it.term == ERROR }?.action
                ?: actions.defaultAction(start)
        }

    /** The reduction of the [state] for each token, or null if the token decides. */
    fun reductionOf(state: Int): Int? = slot(state, Slot.DEFAULT_REDUCE).takeIf { it != 0 }

    fun allActions(state: Int): Sequence<Int> =
        sequence {
            reductionOf(state)?.let { yield(it) }
            actions.entries(slot(state, Slot.ACTIONS)).forEach { yield(it.action) }
        }

    /** The states that a token leads to from the [state]. */
    fun nextStates(state: Int): List<Int> =
        actions
            .entries(slot(state, Slot.ACTIONS))
            .filterNot { it.action.isReduction }
            .map { it.action.value }
            .distinct()
            .toList()

    enum class Slot { FLAGS, ACTIONS, SKIP, TOKENIZERS, DEFAULT_REDUCE, FORCED_REDUCE }

    enum class StateFlag(
        val bit: Int,
    ) {
        SKIPPED(bit = 1),
        ACCEPTING(bit = 2),
    }

    data class Tables(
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
