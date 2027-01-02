package org.dr460nf1r3.dragoneye.feature.assistant.overview

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.NotificationDisplay
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import javax.inject.Inject

/** Whether the alerts of a profile come as notifications, because the app investigates no other ones. */
internal class ShownNotifications
    @Inject
    constructor(
        private val display: NotificationDisplay,
        private val store: NotificationStore,
    ) {
        private val permission = MutableStateFlow(display.canShow())

        fun areOn(profile: ProfileId): Flow<Boolean> =
            combine(permission, store.state(profile)) { isPermitted, state ->
                isPermitted && state.choice != PushChoice.OFF
            }

        /** Android does not tell the app about a change of its permission. */
        fun refresh() {
            permission.value = display.canShow()
        }
    }
