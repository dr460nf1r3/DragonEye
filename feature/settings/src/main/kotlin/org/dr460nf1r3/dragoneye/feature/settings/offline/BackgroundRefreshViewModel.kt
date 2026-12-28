package org.dr460nf1r3.dragoneye.feature.settings.offline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.kept.OfflineStore
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION

@HiltViewModel(assistedFactory = BackgroundRefreshViewModel.Factory::class)
class BackgroundRefreshViewModel
    @AssistedInject
    constructor(
        @Assisted id: String,
        private val store: OfflineStore,
    ) : ViewModel() {
        private val id = ProfileId(id)

        /** Null until the phone has read the choices. */
        val state: StateFlow<BackgroundRefresh?> =
            combine(store.enabled, store.state(this.id), ::BackgroundRefresh)
                .stateIn(viewModelScope, KEEP_FOR_ROTATION, null)

        /** A run in the background can end at the same time, so the [edit] gets the state of this moment. */
        fun change(edit: (ProfileOffline) -> ProfileOffline) {
            viewModelScope.launch { store.updateState(id, edit) }
        }

        @AssistedFactory
        fun interface Factory {
            fun create(id: String): BackgroundRefreshViewModel
        }
    }
