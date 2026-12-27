package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** A profile that is deleted takes its state with it. */
public interface NotificationStore {
    public val rules: Flow<NotificationRules>

    public suspend fun updateRules(change: (NotificationRules) -> NotificationRules)

    public fun state(profile: ProfileId): Flow<ProfileNotifications>

    /** Two changes at the same time are both kept. */
    public suspend fun updateState(
        profile: ProfileId,
        change: (ProfileNotifications) -> ProfileNotifications,
    )
}
