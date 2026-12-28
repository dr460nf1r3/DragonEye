package org.dr460nf1r3.dragoneye.core.dashboard.regex

/** One step of a search. The number of an instruction is its place in the program. */
internal sealed interface Instruction {
    /** Continues with the next instruction if the text fits. */
    sealed interface Reading : Instruction

    /** Decides which instruction is the next one. */
    sealed interface Turning : Instruction

    /** Reads one sign, to the left if [isBackward]. */
    data class Read(
        val test: SymbolTest,
        val isBackward: Boolean,
    ) : Reading

    /** Reads as many signs as it can, and gives them back one by one. */
    data class ReadAll(
        val test: SymbolTest,
        val min: Int,
        val max: Int,
        val isBackward: Boolean,
    ) : Reading

    /** Reads the text of a group again. */
    data class ReadGroup(
        val number: Int,
        val isBackward: Boolean,
    ) : Reading

    data class Check(
        val test: EdgeTest,
    ) : Reading

    /** Keeps the place in the [slot]. */
    data class Keep(
        val slot: Int,
    ) : Instruction

    data class Clear(
        val slots: IntRange,
    ) : Instruction

    /** Goes to [second] if the way from [first] has no result. */
    data class Try(
        val first: Int,
        val second: Int,
    ) : Turning

    data class Go(
        val target: Int,
    ) : Turning

    /** Starts the next round of a repetition, or goes to the [exit]. The slot [counter] has the number of rounds. */
    data class Round(
        val times: PatternNode.Times,
        val counter: Int,
        val exit: Int,
    ) : Turning

    /** Ends a round that began at the place in the slot [start], and goes back to the [round]. */
    data class RoundEnd(
        val min: Int,
        val counter: Int,
        val start: Int,
        val round: Int,
    ) : Turning

    /** Searches with the instructions up to the next [Done] without a move of the place. */
    data class Look(
        val isNegative: Boolean,
        val exit: Int,
    ) : Turning

    data object Done : Instruction
}
