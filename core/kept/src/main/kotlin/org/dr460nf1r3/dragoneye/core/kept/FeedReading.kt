package org.dr460nf1r3.dragoneye.core.kept

import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.StackError

/** What a screen knows about a value. The [problem] is the one of the last attempt that ended. */
public data class FeedReading<out T>(
    val last: Dated<T>? = null,
    val problem: StackError? = null,
    val isLoading: Boolean = false,
)
