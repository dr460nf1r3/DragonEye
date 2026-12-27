package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.compose.runtime.Immutable

@Immutable
sealed interface SettingsState {
    data object Loading : SettingsState

    data class Content(
        val profiles: List<ProfileSummary>,
        val appLock: AppLockOption,
    ) : SettingsState
}
