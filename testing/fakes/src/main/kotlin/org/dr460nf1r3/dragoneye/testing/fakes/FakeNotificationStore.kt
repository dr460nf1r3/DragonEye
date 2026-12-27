package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications

class FakeNotificationStore : NotificationStore {
    /** Each change fails with this error while it is not null. */
    var error: StackError? = null
    private val states = MutableStateFlow(emptyMap<ProfileId, ProfileNotifications>())
    override val rules = MutableStateFlow(NotificationRules())

    override suspend fun updateRules(change: (NotificationRules) -> NotificationRules): Outcome<Unit> =
        error.orElse { rules.update(change) }

    override fun state(profile: ProfileId): Flow<ProfileNotifications> =
        states.map { it[profile] ?: ProfileNotifications() }

    override suspend fun updateState(
        profile: ProfileId,
        change: (ProfileNotifications) -> ProfileNotifications,
    ): Outcome<Unit> =
        error.orElse { states.update { it + (profile to change(it[profile] ?: ProfileNotifications())) } }
}
