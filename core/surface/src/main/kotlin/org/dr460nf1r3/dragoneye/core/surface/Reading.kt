package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.serialization.Serializable

/**
 * The [last] value that the server gave, and the [problem] of the newest attempt. A failure keeps the value, except the
 * end of the session.
 */
@Serializable
public data class Reading<out T>(
    val last: Dated<T>? = null,
    val problem: ReadProblem? = null,
)
