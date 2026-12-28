package org.dr460nf1r3.dragoneye.core.dashboard.regex

private const val NO_WAY = -1

/** The search in one [text]. It tries the ways in the order of ECMAScript. */
internal class PatternSearch(
    private val program: PatternProgram,
    private val text: String,
    private val limit: StepLimit,
) {
    private val state = SearchState(program.slots)
    private val reader =
        TextReader(text = text, state = state, limit = limit, isIgnoringCase = program.flags.isIgnoringCase)

    /** The slots of the first place at or after [from], or null. */
    fun next(from: Int): IntArray? {
        val last = if (program.flags.isSticky) from else text.length
        val isFound =
            (from..last).any { start ->
                state.startAt(start)
                isFoundFrom(instruction = 0)
            }
        return if (isFound) state.slots.copyOf() else null
    }

    private fun isFoundFrom(instruction: Int): Boolean {
        val firstWay = state.openWays
        var next = instruction
        while (next != NO_WAY && program.instructions[next] != Instruction.Done) {
            limit.count(1, kept = state.openWays + state.madeChanges)
            next = follow(program.instructions[next], next + 1)
            if (next == NO_WAY && state.openWays > firstWay) next = state.goBack()
        }
        return next != NO_WAY
    }

    private fun follow(
        instruction: Instruction,
        following: Int,
    ): Int =
        when (instruction) {
            is Instruction.Reading -> if (reader.reads(instruction, following)) following else NO_WAY
            is Instruction.Turning -> turn(instruction, following)
            is Instruction.Keep -> following.also { state.change(instruction.slot, value = state.position) }
            is Instruction.Clear -> following.also { clear(instruction.slots) }
            Instruction.Done -> following
        }

    private fun turn(
        instruction: Instruction.Turning,
        following: Int,
    ): Int =
        when (instruction) {
            is Instruction.Try -> instruction.first.also { state.keepWay(instruction.second) }
            is Instruction.Go -> instruction.target
            is Instruction.Round -> startRound(instruction, following)
            is Instruction.RoundEnd -> endRound(instruction)
            is Instruction.Look -> if (isAhead(following) != instruction.isNegative) instruction.exit else NO_WAY
        }

    // Empty groups in a repetition can clear thousands of slots in each round.
    private fun clear(slots: IntRange) {
        limit.count(slots.count())
        state.clear(slots)
    }

    private fun startRound(
        instruction: Instruction.Round,
        following: Int,
    ): Int {
        val rounds = roundsIn(instruction.counter)
        val times = instruction.times
        return when {
            rounds < times.min -> following
            rounds == times.max -> instruction.exit
            times.isGreedy -> following.also { state.keepWay(instruction.exit) }
            else -> instruction.exit.also { state.keepWay(following) }
        }
    }

    // A round that reads nothing would never end, so it only counts if the pattern needs it.
    private fun endRound(instruction: Instruction.RoundEnd): Int {
        val rounds = roundsIn(instruction.counter)
        val isEmpty = state.slots[instruction.start] == state.position
        if (rounds >= instruction.min && isEmpty) return NO_WAY
        state.change(instruction.counter, value = rounds + 1)
        return instruction.round
    }

    private fun roundsIn(counter: Int): Int = state.slots[counter].coerceAtLeast(0)

    private fun isAhead(instruction: Int): Boolean {
        val position = state.position
        val ways = state.openWays
        val changes = state.madeChanges
        val isFound = isFoundFrom(instruction)
        state.forgetWaysAfter(ways)
        if (!isFound) state.undoTo(changes)
        state.position = position
        return isFound
    }
}
