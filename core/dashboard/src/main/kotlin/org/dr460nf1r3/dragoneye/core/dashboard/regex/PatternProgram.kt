package org.dr460nf1r3.dragoneye.core.dashboard.regex

private const val SLOTS_OF_GROUP = 2

/**
 * The instructions of a pattern. The slots have the start and the end of each group, and then the state of the
 * repetitions. The first group is the whole place.
 */
internal data class PatternProgram(
    /** The text in the dashboard. */
    val expression: String,
    val instructions: List<Instruction>,
    val slots: Int,
    val groups: PatternGroups,
    val flags: PatternFlags,
)

internal fun programOf(
    expression: String,
    pattern: String,
    flags: PatternFlags,
): PatternProgram {
    val groups = groupsOf(pattern)
    val writer = ProgramWriter(firstFreeSlot = (groups.count + 1) * SLOTS_OF_GROUP)
    writer.write(PatternNode.Group(0, PatternReader(pattern, flags, groups).read()), isBackward = false)
    return PatternProgram(
        expression = expression,
        instructions = writer.finished(),
        slots = writer.slots,
        groups = groups,
        flags = flags,
    )
}

internal fun startSlotOf(group: Int): Int = group * SLOTS_OF_GROUP

internal fun endSlotOf(group: Int): Int = startSlotOf(group) + 1
