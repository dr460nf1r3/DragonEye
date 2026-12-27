package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.flow.Flow

public interface ProfileStore {
    public val profiles: Flow<List<Profile>>

    /** Null when there is no profile. */
    public val active: Flow<Profile?>

    /** Adds the profile, or replaces the one with the same ID. The first profile becomes the active one. */
    public suspend fun save(profile: Profile)

    public suspend fun activate(id: ProfileId)

    /** Also makes another profile active if [id] is the active one. The caller signs out first. */
    public suspend fun delete(id: ProfileId)
}
