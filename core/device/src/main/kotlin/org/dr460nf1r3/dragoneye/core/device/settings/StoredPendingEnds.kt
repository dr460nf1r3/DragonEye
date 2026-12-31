package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId

@Serializable
internal data class StoredPendingEnds(
    val ends: Set<PendingEnd> = emptySet(),
    /** The profiles whose login may still be in the file of the logins. */
    val logins: Set<ProfileId> = emptySet(),
    /** Those of the [logins] that must also end at the server. */
    val signedOut: Set<ProfileId> = emptySet(),
)
