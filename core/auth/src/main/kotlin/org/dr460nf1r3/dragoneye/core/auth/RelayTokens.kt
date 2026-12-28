package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * The access tokens of the relays, which the operators create. A token belongs to the relay URL that the profile has
 * when the user saves it. [Sessions.signOut] deletes it too.
 */
public interface RelayTokens {
    /** False if the profile has no relay, or another one than at the time when the token was saved. */
    public fun isSaved(profile: Profile): Flow<Boolean>

    /** Takes the text that the user pasted. The relay does not check the token before the first request. */
    public suspend fun save(
        profile: Profile,
        pasted: String,
    ): Outcome<Unit>

    public suspend fun delete(profile: ProfileId): Outcome<Unit>
}
