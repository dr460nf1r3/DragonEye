package org.dr460nf1r3.dragoneye.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner
import org.dr460nf1r3.dragoneye.core.auth.owner.allOwned
import org.dr460nf1r3.dragoneye.core.auth.owner.owned
import org.dr460nf1r3.dragoneye.core.model.AlertListSettings
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.model.togetherIn
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.WelcomeKey
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblems
import javax.inject.Inject

@HiltViewModel
class ShellViewModel
    @Inject
    constructor(
        profiles: ProfileStore,
        appearance: AppearanceSettings,
        sessions: Sessions,
        alertList: AlertListSettings,
        data: AllProfileData,
        private val silences: SilenceProblems,
    ) : ViewModel() {
        /** Only the first value counts, because the user then moves on alone. */
        val state: StateFlow<ShellState> =
            profiles.profiles
                .take(1)
                .map { ShellState.Ready(start = if (it.isEmpty()) FIRST_RUN else listOf(DashboardListKey)) }
                .stateIn(viewModelScope, SharingStarted.Eagerly, ShellState.Loading)

        /** Null until the files are read. */
        val owner: StateFlow<ScreenOwner?> =
            profiles
                .owned(sessions)
                .map { it.owner }
                .stateIn(viewModelScope, SharingStarted.Eagerly, null)

        /** Null until the files are read. */
        val allOwners: StateFlow<AllOwners?> =
            combine(profiles.allOwned(sessions), alertList.togetherIn(profiles.profiles)) { all, together ->
                AllOwners(all.map { it.owner }, isShared = together != null)
            }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        /** True while the phone has data of an ended user that it cannot delete. */
        val dataLeft: StateFlow<Boolean> = data.dataLeft.stateIn(viewModelScope, SharingStarted.Eagerly, false)

        /** What the user must learn about a write whose screen is closed, or null. */
        val silenceProblem: StateFlow<SilenceProblem?> =
            silences.first.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        /** Null until the file is read, because the first screen must not change its colours. */
        val colors: StateFlow<ThemeColors?> =
            appearance.appearance
                .map { it.colors }
                .stateIn(viewModelScope, SharingStarted.Eagerly, null)

        private val active = profiles.active.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        /** Where the user signs in to the active profile. Without a profile there is only the way to add one. */
        val loginScreen: NavKey get() = active.value?.let { ProfileKey(it.id.value) } ?: SettingsKey

        fun close(problem: SilenceProblem) {
            silences.close(problem)
        }

        private companion object {
            /** The user can leave the onboarding, and then comes to the screen that a later start shows. */
            val FIRST_RUN = listOf(DashboardListKey, WelcomeKey)
        }
    }
