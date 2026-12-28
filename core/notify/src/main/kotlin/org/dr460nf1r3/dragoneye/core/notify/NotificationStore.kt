package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** A profile that is deleted takes its state with it. */
public interface NotificationStore {
    public val rules: Flow<NotificationRules>

    /** The rules stay as they are if the device cannot write them. */
    public suspend fun updateRules(change: (NotificationRules) -> NotificationRules): Outcome<Unit>

    public fun state(profile: ProfileId): Flow<ProfileNotifications>

    /**
     * Two changes at the same time are both kept. The state stays as it is if the device cannot write it. A change for
     * a profile that does not exist fails too, because an answer for it can come after its delete.
     */
    public suspend fun updateState(
        profile: ProfileId,
        change: (ProfileNotifications) -> ProfileNotifications,
    ): Outcome<Unit>
}
