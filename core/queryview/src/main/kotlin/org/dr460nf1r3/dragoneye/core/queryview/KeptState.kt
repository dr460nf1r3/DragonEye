package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.runtime.Immutable

/** What a screen shows about the queries that the phone keeps. */
@Immutable
public data class KeptState(
    /** The names of the saved queries, which a new one can replace. */
    val savedNames: Set<String> = emptySet(),
    /** Until its message is gone. */
    val notice: KeptNotice? = null,
)
