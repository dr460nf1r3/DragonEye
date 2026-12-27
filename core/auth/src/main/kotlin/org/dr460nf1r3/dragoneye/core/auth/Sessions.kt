package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

public interface Sessions {
    public fun state(profile: ProfileId): Flow<SessionState>

    /** Stores the pending login before it returns, so the login survives the end of the process. */
    public suspend fun beginLogin(profile: Profile): Outcome<LoginRequest>

    /** Takes the complete redirect URI. Two calls with the same URI give the same result. */
    public suspend fun completeLogin(callback: String): LoginResult

    public suspend fun signOut(profile: ProfileId)
}
