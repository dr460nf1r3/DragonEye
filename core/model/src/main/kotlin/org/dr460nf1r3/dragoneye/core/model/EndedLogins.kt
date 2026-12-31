package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.flow.Flow

/**
 * The profiles whose login may still be on the phone although the user signed out. Nobody may use such a login, also
 * not after a new start of the app.
 */
public interface EndedLogins {
    public val profiles: Flow<Set<ProfileId>>

    /**
     * Those of the [profiles] whose user signed out. Only their login also ends at the server. The login of a deleted
     * profile can still be in use, because a restore of a backup gives it to another profile.
     */
    public val signedOut: Flow<Set<ProfileId>>

    /** Call it after a write that left no login of the [profiles]. */
    public suspend fun onDeleted(profiles: Set<ProfileId>)
}
