package org.dr460nf1r3.dragoneye.feature.settings.offline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.kept.OfflineStore
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import javax.inject.Inject

@HiltViewModel
class SavedDataViewModel
    @Inject
    constructor(
        private val store: OfflineStore,
        kept: KeptStore,
        private val writer: KeptWriter,
        data: AllProfileData,
    ) : ViewModel() {
        private val attempt = MutableStateFlow(0)
        private val hasFailed = MutableStateFlow(false)

        /** Null until the phone has measured the data. */
        val state: StateFlow<SavedData?> =
            combine(
                flow = store.enabled,
                flow2 = attempt,
                flow3 = hasFailed,
                flow4 = data.dataLeft,
            ) { isOn, _, hasFailed, isOldDataLeft ->
                SavedData(
                    isOn = isOn,
                    size = kept.size(),
                    hasDeletionFailed = hasFailed,
                    isOldDataLeft = isOldDataLeft,
                )
            }.stateIn(viewModelScope, KEEP_FOR_ROTATION, null)

        /** If the phone cannot save the choice, the writer goes on, so the data stays too. */
        fun setOn(isOn: Boolean) {
            complete {
                val isSaved = store.setEnabled(isOn) is Outcome.Success
                if (isSaved && !isOn) deleteAll()
            }
        }

        fun delete() {
            complete { deleteAll() }
        }

        /** The other screens and the background save data while this screen is not visible. */
        fun measure() {
            attempt.update { it + 1 }
        }

        // The order continues if the user leaves the screen, or data could stay that the user does not want.
        private fun complete(order: suspend () -> Unit) {
            viewModelScope.launch { withContext(NonCancellable) { order() } }
        }

        private suspend fun deleteAll() {
            hasFailed.value = writer.clear() is Outcome.Failure
            measure()
        }
    }
