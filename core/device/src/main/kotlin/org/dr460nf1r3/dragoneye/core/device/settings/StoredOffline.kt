package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.model.ProfileId

@Serializable
internal data class StoredOffline(
    val isOn: Boolean = true,
    val profiles: Map<ProfileId, ProfileOffline> = emptyMap(),
)
