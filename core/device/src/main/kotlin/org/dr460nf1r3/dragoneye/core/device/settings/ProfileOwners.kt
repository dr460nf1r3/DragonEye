package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import java.security.MessageDigest

/** Says whose data a profile has now. Another user or another Grafana is another owner. */
internal class ProfileOwners(
    private val profiles: ProfileStore,
    /** The login name, or null without a session. */
    private val userOf: (ProfileId) -> Flow<String?>,
) {
    /** A digest, so a file that is not encrypted does not have the name or the address. Null without a session. */
    fun owner(profile: ProfileId): Flow<String?> =
        combine(profiles.profiles, userOf(profile)) { all, user ->
            val grafanaUrl = all.find { it.id == profile }?.grafanaUrl
            if (grafanaUrl == null || user == null) null else digestOf("$grafanaUrl\n$user")
        }.distinctUntilChanged()

    /** Null also if the [profile] has another address now, because a late answer of the server before has no owner. */
    suspend fun ownerFor(profile: Profile): String? {
        val user = userOf(profile.id).first() ?: return null
        return digestOf("${profile.grafanaUrl}\n$user").takeIf { it == owner(profile.id).first() }
    }
}

internal fun digestOf(text: String): String =
    MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).toHexString()
