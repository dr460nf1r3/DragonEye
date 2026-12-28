package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.PendingEnd

@Serializable
internal data class StoredPendingEnds(
    val ends: Set<PendingEnd> = emptySet(),
)
