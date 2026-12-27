package org.dr460nf1r3.dragoneye.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileFormKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.push.NotificationTarget
import javax.inject.Inject

@HiltViewModel
class ShellViewModel
    @Inject
    constructor(
        private val profiles: ProfileStore,
        appearance: AppearanceSettings,
    ) : ViewModel() {
        /** Only the first value counts, because the user then moves on alone. */
        val state: StateFlow<ShellState> =
            profiles.profiles
                .take(1)
                .map { ShellState.Ready(start = if (it.isEmpty()) FIRST_RUN else listOf(DashboardListKey)) }
                .stateIn(viewModelScope, SharingStarted.Eagerly, ShellState.Loading)

        /** Null until the file is read, because the first screen must not change its colours. */
        val colors: StateFlow<ThemeColors?> =
            appearance.appearance
                .map { it.colors }
                .stateIn(viewModelScope, SharingStarted.Eagerly, null)

        private val active = profiles.active.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        private val opened = Channel<NavKey>(Channel.UNLIMITED)

        /** The screens that a touch on a notification opens. */
        val links: Flow<NavKey> = opened.receiveAsFlow()

        /** Where the user signs in to the active profile. Without a profile there is only the way to add one. */
        val loginScreen: NavKey get() = active.value?.let { ProfileKey(it.id.value) } ?: SettingsKey

        /** A notification can stay longer than its profile. */
        internal fun open(target: NotificationTarget) {
            viewModelScope.launch {
                if (profiles.profiles.first().any { it.id == target.profile }) {
                    profiles.activate(target.profile)
                    opened.send(target.screen)
                }
            }
        }

        private companion object {
            /** The user can leave the form, and then comes to the screens that a later start shows. */
            val FIRST_RUN = listOf(DashboardListKey, SettingsKey, ProfileFormKey(id = null))
        }
    }
