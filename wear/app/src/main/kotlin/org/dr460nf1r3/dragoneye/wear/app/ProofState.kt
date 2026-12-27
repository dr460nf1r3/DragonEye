package org.dr460nf1r3.dragoneye.wear.app

import org.dr460nf1r3.dragoneye.core.wear.SyncProof

/** The data item and the [question] show separately, because each of them can work without the other one. */
internal data class ProofState(
    /** Null if no phone wrote a data item. */
    val item: SyncProof? = null,
    val question: Question = Question.Open,
)
