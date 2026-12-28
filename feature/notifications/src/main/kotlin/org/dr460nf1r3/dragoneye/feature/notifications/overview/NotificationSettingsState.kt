package org.dr460nf1r3.dragoneye.feature.notifications.overview

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.feature.notifications.profile.ProfileSettings

@Immutable
internal sealed interface NotificationSettingsState {
    data object Loading : NotificationSettingsState

    data class Content(
        /** Null if the app has no profile. */
        val profile: ProfileSettings?,
        val rules: NotificationRules,
        val isAppLockEnabled: Boolean,
        /** Why the last change was not saved. */
        val problem: StackError? = null,
    ) : NotificationSettingsState
}
