package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications

class FakeNotificationStore :
    FakeProfileStates<ProfileNotifications>(ProfileNotifications()),
    NotificationStore {
    override val rules = MutableStateFlow(NotificationRules())

    override suspend fun updateRules(change: (NotificationRules) -> NotificationRules): Outcome<Unit> =
        error.orElse { rules.update(change) }
}
