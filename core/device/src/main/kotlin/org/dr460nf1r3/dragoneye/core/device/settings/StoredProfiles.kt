package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

@Serializable
internal data class StoredProfiles(
    val profiles: List<Profile> = emptyList(),
    val active: ProfileId? = null,
    /** The mark of the last restore of a backup. The start of the app reads from it if this restore was complete. */
    val restore: String? = null,
)
