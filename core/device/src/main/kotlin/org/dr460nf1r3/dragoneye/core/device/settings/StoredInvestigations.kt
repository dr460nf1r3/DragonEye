package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.ProfileInvestigations

@Serializable
internal data class StoredInvestigations(
    val profiles: Map<ProfileId, OfUser> = emptyMap(),
) {
    /** The investigations of one profile with the digest of their [user]. */
    @Serializable
    data class OfUser(
        val user: String,
        val investigations: ProfileInvestigations,
    )
}

internal fun StoredInvestigations.ofUser(
    profile: ProfileId,
    user: String,
): ProfileInvestigations = profiles[profile]?.takeIf { it.user == user }?.investigations ?: ProfileInvestigations()
