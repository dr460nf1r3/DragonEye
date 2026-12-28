package org.dr460nf1r3.dragoneye.shell

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.WelcomeKey
import javax.inject.Inject

@HiltViewModel
class ShellViewModel
    @Inject
    constructor(
        profiles: ProfileStore,
        appearance: AppearanceSettings,
        owners: ProfileOwners,
        data: AllProfileData,
        saved: SavedStateHandle,
    ) : ViewModel() {
        private val users = saved.getMutableStateFlow(key = USERS, initialValue = Json.encodeToString(SeenUsers()))

        /**
         * Another number means that the screens have another user or another profile. A profile without a session
         * still belongs to its last user.
         */
        val userChanges: StateFlow<Int> =
            users.map { changesOf(it) }.stateIn(viewModelScope, SharingStarted.Eagerly, changesOf(users.value))

        /** Only the first value counts, because the user then moves on alone. */
        val state: StateFlow<ShellState> =
            profiles.profiles
                .take(1)
                .map { ShellState.Ready(start = if (it.isEmpty()) FIRST_RUN else listOf(DashboardListKey)) }
                .stateIn(viewModelScope, SharingStarted.Eagerly, ShellState.Loading)

        /** True while the phone has data of an ended user that it cannot delete. */
        val dataLeft: StateFlow<Boolean> = data.dataLeft.stateIn(viewModelScope, SharingStarted.Eagerly, false)

        /** Null until the file is read, because the first screen must not change its colours. */
        val colors: StateFlow<ThemeColors?> =
            appearance.appearance
                .map { it.colors }
                .stateIn(viewModelScope, SharingStarted.Eagerly, null)

        private val active = profiles.active.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        /** Where the user signs in to the active profile. Without a profile there is only the way to add one. */
        val loginScreen: NavKey get() = active.value?.let { ProfileKey(it.id.value) } ?: SettingsKey

        init {
            viewModelScope.launch {
                profiles.activeAndOwners(owners).collect { (active, now) ->
                    users.update { Json.encodeToString(Json.decodeFromString<SeenUsers>(it).after(active, now)) }
                }
            }
        }

        private companion object {
            const val USERS = "users"

            /** The user can leave the onboarding, and then comes to the screen that a later start shows. */
            val FIRST_RUN = listOf(DashboardListKey, WelcomeKey)

            fun changesOf(users: String): Int = Json.decodeFromString<SeenUsers>(users).changes
        }
    }

@OptIn(ExperimentalCoroutinesApi::class)
private fun ProfileStore.activeAndOwners(owners: ProfileOwners): Flow<Pair<String?, Map<String, String?>>> {
    val ownerOfEach =
        profiles.flatMapLatest { all ->
            val each = all.map { profile -> owners.owner(profile).map { profile.id.value to it } }
            if (each.isEmpty()) flowOf(emptyMap()) else combine(each) { it.toMap() }
        }
    return combine(active, ownerOfEach) { active, all -> active?.run { id.value } to all }
}
