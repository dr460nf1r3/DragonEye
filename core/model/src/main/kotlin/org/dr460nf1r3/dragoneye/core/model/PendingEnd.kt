package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.Serializable

/** The [end] of a profile whose data may still be on the phone. It has no content of a server. */
@Serializable
public data class PendingEnd(
    val profile: ProfileId,
    val end: ProfileEnd,
)
