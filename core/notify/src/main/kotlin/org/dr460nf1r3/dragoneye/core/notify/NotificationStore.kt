package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileStates

public interface NotificationStore : ProfileStates<ProfileNotifications> {
    public val rules: Flow<NotificationRules>

    /** The rules stay as they are if the device cannot write them. */
    public suspend fun updateRules(change: (NotificationRules) -> NotificationRules): Outcome<Unit>
}
