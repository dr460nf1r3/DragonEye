package org.dr460nf1r3.dragoneye.feature.notifications.overview

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import javax.inject.Inject

/** Saves what the user changes, and keeps the reason if the phone cannot do it. */
internal class SettingsChanges
    @Inject
    constructor(
        private val own: OwnProfile,
        private val store: NotificationStore,
    ) {
        private val current = MutableStateFlow<StackError?>(null)

        /** Null after [forgetProblem]. */
        val problem: StateFlow<StackError?> = current.asStateFlow()

        fun forgetProblem() {
            current.value = null
        }

        /** Changes the active profile. True if it is saved. */
        suspend fun changeProfile(change: (ProfileNotifications) -> ProfileNotifications): Boolean {
            val profile = own.current()
            return profile != null && isSaved(store.updateState(profile.id, change))
        }

        suspend fun changeRules(change: (NotificationRules) -> NotificationRules) {
            isSaved(store.updateRules(change))
        }

        private fun isSaved(answer: Outcome<Unit>): Boolean {
            if (answer is Outcome.Failure) current.value = answer.error
            return answer is Outcome.Success
        }
    }
