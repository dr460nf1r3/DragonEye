package org.dr460nf1r3.dragoneye.relay

import java.time.Instant

/** What the operator sees of a user. */
data class UserSummary(
    val user: RelayUser,
    val devices: Int,
    /** Null if the user never sent a request. */
    val seenAt: Instant?,
)
