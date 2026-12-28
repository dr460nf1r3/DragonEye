package org.dr460nf1r3.dragoneye.core.dashboard.regex

import org.dr460nf1r3.dragoneye.core.dashboard.regex.PatternNode.Times

/** Translates the parts of a pattern. In a look-behind, it reads the text to the left. */
internal class ProgramWriter(
    firstFreeSlot: Int,
) {
    private val instructions = mutableListOf<Instruction>()

    var slots = firstFreeSlot
        private set

    fun finished(): List<Instruction> = instructions + Instruction.Done

    fun write(
        node: PatternNode,
        isBackward: Boolean,
    ) {
        when (node) {
            is PatternNode.Sequence -> {
                node.parts.run { if (isBackward) asReversed() else this }.forEach {
                    write(it, isBackward)
                }
            }

            is PatternNode.Choice -> {
                choice(node.options, isBackward)
            }

            is PatternNode.Symbol -> {
                instructions += Instruction.Read(node.test, isBackward)
            }

            is PatternNode.Edge -> {
                instructions += Instruction.Check(node.test)
            }

            is PatternNode.Group -> {
                group(node, isBackward)
            }

            is PatternNode.Reference -> {
                instructions += Instruction.ReadGroup(node.number, isBackward)
            }

            is PatternNode.Repeat -> {
                repeat(node, isBackward)
            }

            is PatternNode.Look -> {
                look(node)
            }
        }
    }

    private fun choice(
        options: List<PatternNode>,
        isBackward: Boolean,
    ) {
        val ends =
            options.dropLast(1).map { option ->
                val start = reserve()
                write(option, isBackward)
                reserve().also { instructions[start] = Instruction.Try(first = start + 1, second = instructions.size) }
            }
        write(options.last(), isBackward)
        ends.forEach { instructions[it] = Instruction.Go(instructions.size) }
    }

    private fun group(
        node: PatternNode.Group,
        isBackward: Boolean,
    ) {
        val slots = listOf(startSlotOf(node.number), endSlotOf(node.number))
        val (first, last) = if (isBackward) slots.asReversed() else slots
        instructions += Instruction.Keep(first)
        write(node.content, isBackward)
        instructions += Instruction.Keep(last)
    }

    private fun repeat(
        node: PatternNode.Repeat,
        isBackward: Boolean,
    ) {
        val content = node.content
        if (content is PatternNode.Symbol && node.times.isGreedy) {
            instructions +=
                node.times.run {
                    Instruction.ReadAll(test = content.test, min = min, max = max, isBackward = isBackward)
                }
        } else {
            rounds(node, node.times, isBackward)
        }
    }

    private fun rounds(
        node: PatternNode.Repeat,
        times: Times,
        isBackward: Boolean,
    ) {
        val counter = slots++
        val start = slots++
        instructions += Instruction.Clear(counter..counter)
        val round = reserve()
        instructions += Instruction.Keep(start)
        if (!node.groups.isEmpty()) {
            instructions += Instruction.Clear(startSlotOf(node.groups.first)..endSlotOf(node.groups.last))
        }
        write(node.content, isBackward)
        instructions += Instruction.RoundEnd(min = times.min, counter = counter, start = start, round = round)
        instructions[round] = Instruction.Round(times, counter, exit = instructions.size)
    }

    private fun look(node: PatternNode.Look) {
        val start = reserve()
        write(node.content, isBackward = !node.isAhead)
        instructions += Instruction.Done
        instructions[start] = Instruction.Look(node.isNegative, exit = instructions.size)
    }

    // The target is only known after the next instructions.
    private fun reserve(): Int {
        instructions += Instruction.Done
        return instructions.lastIndex
    }
}
