package org.dr460nf1r3.dragoneye.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.loginNames
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileFormKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ShellViewModel
    @Inject
    constructor(
        profiles: ProfileStore,
        appearance: AppearanceSettings,
        sessions: Sessions,
    ) : ViewModel() {
        /** Only the first value counts, because the user then moves on alone. */
        val state: StateFlow<ShellState> =
            profiles.profiles
                .take(1)
                .map { ShellState.Ready(start = if (it.isEmpty()) FIRST_RUN else listOf(DashboardListKey)) }
                .stateIn(viewModelScope, SharingStarted.Eagerly, ShellState.Loading)

        /** Null until the files are read. */
        val owner: StateFlow<QueryOwner?> =
            profiles.active
                .distinctUntilChangedBy { it?.id to it?.grafanaUrl }
                .flatMapLatest { profile -> profile?.let { ownersOf(it, sessions) } ?: flowOf(QueryOwner()) }
                .stateIn(viewModelScope, SharingStarted.Eagerly, null)

        /** Null until the file is read, because the first screen must not change its colours. */
        val colors: StateFlow<ThemeColors?> =
            appearance.appearance
                .map { it.colors }
                .stateIn(viewModelScope, SharingStarted.Eagerly, null)

        private val active = profiles.active.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        /** Where the user signs in to the active profile. Without a profile there is only the way to add one. */
        val loginScreen: NavKey get() = active.value?.let { ProfileKey(it.id.value) } ?: SettingsKey

        private fun ownersOf(
            profile: Profile,
            sessions: Sessions,
        ) = sessions.loginNames(profile.id).map {
            QueryOwner(profile = profile.id, server = profile.grafanaUrl, user = it)
        }

        private companion object {
            /** The user can leave the form, and then comes to the screens that a later start shows. */
            val FIRST_RUN = listOf(DashboardListKey, SettingsKey, ProfileFormKey(id = null))
        }
    }
