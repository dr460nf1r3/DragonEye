package org.dr460nf1r3.dragoneye.core.dashboard.regex

/** Moves the place of a search over the signs of the [text] that fit. */
internal class TextReader(
    private val text: String,
    private val state: SearchState,
    private val limit: StepLimit,
    private val isIgnoringCase: Boolean,
) {
    fun reads(
        instruction: Instruction.Reading,
        following: Int,
    ): Boolean =
        when (instruction) {
            is Instruction.Read -> readsSymbol(instruction.test, instruction.isBackward)
            is Instruction.ReadAll -> readsAll(instruction, following)
            is Instruction.ReadGroup -> readsGroup(instruction)
            is Instruction.Check -> instruction.test.accepts(text, state.position)
        }

    private fun readsSymbol(
        test: SymbolTest,
        isBackward: Boolean,
    ): Boolean {
        val symbol = text.getOrNull(if (isBackward) state.position - 1 else state.position)
        val isAccepted = symbol != null && test.accepts(symbol)
        if (isAccepted) state.position += if (isBackward) -1 else 1
        return isAccepted
    }

    private fun readsAll(
        instruction: Instruction.ReadAll,
        following: Int,
    ): Boolean {
        var found = 0
        while (found < instruction.max && readsSymbol(instruction.test, instruction.isBackward)) found++
        limit.count(found)
        val spare = found - instruction.min
        if (spare > 0) state.keepWay(following, spare = if (instruction.isBackward) -spare else spare)
        return spare >= 0
    }

    // A group that found nothing is an empty text.
    private fun readsGroup(instruction: Instruction.ReadGroup): Boolean {
        val start = state.slots[startSlotOf(instruction.number)]
        val end = state.slots[endSlotOf(instruction.number)]
        if (start == EMPTY || end == EMPTY) return true
        val length = end - start
        val from = if (instruction.isBackward) state.position - length else state.position
        limit.count(length)
        val isInText = from >= 0 && from + length <= text.length
        val isFound = isInText && (0..<length).all { isSame(one = text[start + it], other = text[from + it]) }
        if (isFound) state.position = if (instruction.isBackward) from else from + length
        return isFound
    }

    private fun isSame(
        one: Char,
        other: Char,
    ): Boolean = if (isIgnoringCase) LetterCases.capitalOf(one) == LetterCases.capitalOf(other) else one == other
}
