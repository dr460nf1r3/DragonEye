package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.device.digestOf
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/** The owner is a digest, so a file that is not encrypted does not have the name or the address. */
internal class StoredProfileOwners(
    private val profiles: ProfileStore,
    /** The login name, or null without a session. */
    private val userOf: (ProfileId) -> Flow<String?>,
    /** A file that can still have data of an ended user has no owner until this data is gone. */
    private val pending: Flow<Set<PendingEnd>> = flowOf(emptySet()),
    /** Whether one of the ends deletes what the file has of the profile. */
    private val isHidden: (Set<PendingEnd>, ProfileId) -> Boolean = Set<PendingEnd>::hideAll,
) : ProfileOwners {
    fun owner(profile: ProfileId): Flow<String?> = ownerIf(profile) { true }

    override fun owner(profile: Profile): Flow<String?> = ownerIf(profile.id) { it.grafanaUrl == profile.grafanaUrl }

    private fun ownerIf(
        profile: ProfileId,
        isCurrent: (Profile) -> Boolean,
    ): Flow<String?> =
        combine(profiles.profiles, userOf(profile), pending) { all, user, ends ->
            val grafanaUrl = all.find { it.id == profile && isCurrent(it) }?.grafanaUrl
            if (grafanaUrl == null || user == null || isHidden(ends, profile)) null else digestOf("$grafanaUrl\n$user")
        }.distinctUntilChanged()
}
