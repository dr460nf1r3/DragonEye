package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import javax.inject.Inject

/** For the start screen, which the app shows as soon as the profiles are replaced. */
@HiltViewModel
class RestoredViewModel
    @Inject
    constructor(
        private val run: RestoreRun,
    ) : ViewModel() {
        /** How many profiles the last restore brought, or null if there is nothing to tell. */
        val profiles: StateFlow<Int?> =
            run.state
                .map { (it as? RestoreRun.State.Done)?.profiles }
                .stateIn(viewModelScope, KEEP_FOR_ROTATION, null)

        fun close() {
            run.forget()
        }
    }
