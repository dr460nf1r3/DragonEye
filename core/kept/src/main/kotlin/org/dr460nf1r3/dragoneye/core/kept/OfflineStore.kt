package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStates
import org.dr460nf1r3.dragoneye.core.model.StackError

/** What the user decided about the data for offline use. */
public interface OfflineStore : ProfileStates<ProfileOffline> {
    /** True if the phone keeps the last answers of the servers. */
    public val enabled: Flow<Boolean>

    public suspend fun setEnabled(value: Boolean): Outcome<Unit>

    /**
     * Saves what the app found out for the [owner] of the [profile]. It fails with [StackError.SignedOut] if somebody
     * else is the owner now, because an answer can come after a sign-out and the login of another user.
     */
    public suspend fun note(
        profile: Profile,
        owner: String,
        change: (ProfileOffline) -> ProfileOffline,
    ): Outcome<Unit>
}
