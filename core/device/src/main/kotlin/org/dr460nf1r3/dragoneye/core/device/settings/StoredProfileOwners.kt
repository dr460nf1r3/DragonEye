package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import java.security.MessageDigest

/** The owner is a digest, so a file that is not encrypted does not have the name or the address. */
internal class StoredProfileOwners(
    private val profiles: ProfileStore,
    /** The login name, or null without a session. */
    private val userOf: (ProfileId) -> Flow<String?>,
) : ProfileOwners {
    fun owner(profile: ProfileId): Flow<String?> = ownerIf(profile) { true }

    override fun owner(profile: Profile): Flow<String?> = ownerIf(profile.id) { it.grafanaUrl == profile.grafanaUrl }

    private fun ownerIf(
        profile: ProfileId,
        isCurrent: (Profile) -> Boolean,
    ): Flow<String?> =
        combine(profiles.profiles, userOf(profile)) { all, user ->
            val grafanaUrl = all.find { it.id == profile && isCurrent(it) }?.grafanaUrl
            if (grafanaUrl == null || user == null) null else digestOf("$grafanaUrl\n$user")
        }.distinctUntilChanged()
}

internal fun digestOf(text: String): String =
    MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).toHexString()
