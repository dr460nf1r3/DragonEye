package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.AlertListSettings
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.togetherIn
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.settings.overview.ProfileSummary
import org.dr460nf1r3.dragoneye.feature.settings.overview.summaries
import javax.inject.Inject

@HiltViewModel
class ProfileSelectorViewModel
    @Inject
    constructor(
        private val store: ProfileStore,
        private val alertList: AlertListSettings,
        sessions: Sessions,
    ) : ViewModel() {
        /** Empty until the files are read. */
        val profiles: StateFlow<List<ProfileSummary>> =
            store.summaries(sessions).stateIn(viewModelScope, KEEP_FOR_ROTATION, emptyList())

        /** True while the alert list shows all profiles together. */
        val together: StateFlow<Boolean> =
            alertList
                .togetherIn(store.profiles)
                .map { it != null }
                .stateIn(viewModelScope, KEEP_FOR_ROTATION, false)

        /** The alert list then shows all profiles, and the active one stays as it is for the other screens. */
        fun showAll() {
            viewModelScope.launch { alertList.setAllProfiles(true) }
        }

        /** The profile becomes the active one first, so the list never shows the former one in between. */
        fun showOnly(profile: ProfileSummary) {
            viewModelScope.launch {
                if (!profile.isActive) store.activate(profile.id)
                alertList.setAllProfiles(false)
            }
        }

        /** The shell closes the screens of the former profile. */
        fun choose(profile: ProfileSummary) {
            if (!profile.isActive) viewModelScope.launch { store.activate(profile.id) }
        }
    }
