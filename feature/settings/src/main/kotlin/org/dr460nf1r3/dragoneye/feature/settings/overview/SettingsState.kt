package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.UnlockResult

@Immutable
sealed interface SettingsState {
    data object Loading : SettingsState

    data class Content(
        val profiles: List<ProfileSummary>,
        val appLock: AppLockOption,
        val appearance: Appearance = Appearance(),
        /** Why the lock is still on after the user turned it off. */
        val refusal: UnlockResult.Refused? = null,
    ) : SettingsState
}
