package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.model.DeviceUnlock
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.model.ThemeMode
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        profiles: ProfileStore,
        sessions: Sessions,
        private val appLock: AppLockSettings,
        private val screenLock: ScreenLock,
        private val unlock: DeviceUnlock,
        private val appearance: AppearanceSettings,
    ) : ViewModel() {
        private val hasScreenLock = MutableStateFlow(screenLock.isSet())
        private val refusal = MutableStateFlow<UnlockResult.Refused?>(null)

        val state: StateFlow<SettingsState> =
            combine(
                flow = profiles.summaries(sessions),
                flow2 = appLock.enabled,
                flow3 = hasScreenLock,
                flow4 = refusal,
                flow5 = appearance.appearance,
            ) { summaries, isLockEnabled, hasScreenLock, refusal, appearance ->
                SettingsState.Content(
                    profiles = summaries,
                    appLock = appLockOption(isLockEnabled, hasScreenLock),
                    appearance = appearance,
                    refusal = refusal,
                )
            }.stateIn(viewModelScope, KEEP_FOR_ROTATION, SettingsState.Loading)

        /** Turning the lock off needs an unlock, because somebody else could hold the phone while the app is open. */
        fun setAppLock(isEnabled: Boolean) {
            viewModelScope.launch {
                val answer = if (isEnabled) UnlockResult.Unlocked else unlock.request()
                if (answer is UnlockResult.Unlocked) appLock.setEnabled(isEnabled)
                refusal.value = answer as? UnlockResult.Refused
            }
        }

        fun setThemeMode(mode: ThemeMode) {
            viewModelScope.launch { appearance.setMode(mode) }
        }

        fun setThemeColors(colors: ThemeColors) {
            viewModelScope.launch { appearance.setColors(colors) }
        }

        /** The user can add or remove the screen lock in the system settings while this screen is open. */
        fun checkScreenLock() {
            hasScreenLock.value = screenLock.isSet()
        }

        private fun appLockOption(
            isEnabled: Boolean,
            hasScreenLock: Boolean,
        ): AppLockOption =
            when {
                isEnabled -> AppLockOption.ON
                hasScreenLock -> AppLockOption.OFF
                else -> AppLockOption.UNAVAILABLE
            }
    }
