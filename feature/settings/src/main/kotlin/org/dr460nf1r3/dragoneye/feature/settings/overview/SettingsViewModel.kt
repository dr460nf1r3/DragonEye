package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import javax.inject.Inject

private const val KEEP_FOR_ROTATION_MILLIS = 5_000L

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        profiles: ProfileStore,
        private val sessions: Sessions,
        private val appLock: AppLockSettings,
        private val screenLock: ScreenLock,
    ) : ViewModel() {
        private val hasScreenLock = MutableStateFlow(screenLock.isSet())

        val state: StateFlow<SettingsState> =
            combine(
                flow = summaries(profiles),
                flow2 = appLock.enabled,
                flow3 = hasScreenLock,
            ) { summaries, isLockEnabled, hasScreenLock ->
                SettingsState.Content(summaries, appLockOption(isLockEnabled, hasScreenLock))
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(KEEP_FOR_ROTATION_MILLIS), SettingsState.Loading)

        fun setAppLock(isEnabled: Boolean) {
            viewModelScope.launch { appLock.setEnabled(isEnabled) }
        }

        /** The user can add or remove the screen lock in the system settings while this screen is open. */
        fun checkScreenLock() {
            hasScreenLock.value = screenLock.isSet()
        }

        private fun summaries(profiles: ProfileStore): Flow<List<ProfileSummary>> =
            combine(profiles.profiles, profiles.active, ::Pair).flatMapLatest { (all, active) ->
                if (all.isEmpty()) flowOf(emptyList()) else combine(all.map { summary(it, active) }) { it.toList() }
            }

        private fun summary(
            profile: Profile,
            active: Profile?,
        ): Flow<ProfileSummary> =
            sessions.state(profile.id).map { session ->
                ProfileSummary(
                    id = profile.id,
                    name = profile.name,
                    isActive = profile.id == active?.id,
                    session = session,
                )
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
