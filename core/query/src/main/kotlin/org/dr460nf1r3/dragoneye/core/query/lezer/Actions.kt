package org.dr460nf1r3.dragoneye.core.query.lezer

private const val VALUE_MASK = 0xFFFF
private const val REDUCE = 1 shl 16
private const val REPEAT_OR_GOTO = 1 shl 17
private const val STAY = 1 shl 18
private const val DEPTH_SHIFT = 19

/** The node of a place where the text does not follow the grammar. */
internal const val ERROR = 0

// An action is a number with flags. Ported from `src/constants.ts` of `@lezer/lr` 1.4.10 (MIT).

/** The term of a reduction or the next state of a shift. */
internal val Int.value: Int
    get() = this and VALUE_MASK

internal val Int.isReduction: Boolean
    get() = this and REDUCE != 0

/** On a reduction, the node is a repetition. */
internal val Int.isRepeat: Boolean
    get() = this and REPEAT_OR_GOTO != 0

/** On a shift, the state changes and the token stays. */
internal val Int.isGoto: Boolean
    get() = this and REPEAT_OR_GOTO != 0

/** The token is skipped, for example a space. */
internal val Int.isStay: Boolean
    get() = this and STAY != 0

internal val Int.depth: Int
    get() = this shr DEPTH_SHIFT

internal fun reduction(
    term: Int,
    depth: Int,
): Int = REDUCE or term or (depth shl DEPTH_SHIFT)
