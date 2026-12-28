package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.flow.Flow

/** A failure of a change means that the profiles are as before. */
public interface ProfileStore {
    public val profiles: Flow<List<Profile>>

    /** Null when there is no profile. */
    public val active: Flow<Profile?>

    /** Adds the profile, or replaces the one with the same ID. The first profile becomes the active one. */
    public suspend fun save(profile: Profile): Outcome<Unit>

    /**
     * Gives the [change] the stored profile and returns the new one, or null if there is no profile with this [id].
     * No other write comes in between. The [change] can run more than one time.
     */
    public suspend fun update(
        id: ProfileId,
        change: (Profile) -> Profile,
    ): Outcome<Profile?>

    public suspend fun activate(id: ProfileId)

    /**
     * Also makes another profile active if [id] is the active one. The caller signs out first. The profile stays if a
     * part of its data stays, so the user can delete it again.
     */
    public suspend fun delete(id: ProfileId): Outcome<Unit>
}
