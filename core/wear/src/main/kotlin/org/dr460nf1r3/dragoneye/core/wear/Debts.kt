package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem

/** What the phone still has to do for the items of the watch, because Google Play services did not take it. */
public data class Debts(
    /** The profiles whose content must go, each with the problem that the watch then shows. */
    val removals: Map<ProfileId, ReadProblem?> = emptyMap(),
    /** The profiles with an answer of the server that the watch did not get. */
    val updates: Set<ProfileId> = emptySet(),
)

internal operator fun Debts.plus(other: Debts): Debts = Debts(removals + other.removals, updates + other.updates)
