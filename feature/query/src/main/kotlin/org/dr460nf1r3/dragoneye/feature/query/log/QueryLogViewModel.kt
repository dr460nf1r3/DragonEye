package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.core.query.log.withoutHistory
import javax.inject.Inject

private const val KEEP_FOR_ROTATION_MILLIS = 5_000L

@HiltViewModel
internal class QueryLogViewModel
    @Inject
    constructor(
        profiles: ProfileStore,
        private val store: QueryLogStore,
    ) : ViewModel() {
        private val deletion = MutableStateFlow<Deletion?>(null)

        val state: StateFlow<QueryLogState> =
            profiles.active
                .map { it?.id }
                .distinctUntilChanged()
                .flatMapLatest { profile -> if (profile == null) flowOf(QueryLogState.NoProfile) else log(profile) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(KEEP_FOR_ROTATION_MILLIS),
                    initialValue = QueryLogState.Loading,
                )

        fun delete(query: LoggedQuery) =
            change { profile ->
                store.update(profile) { it.without(query) }
                deletion.value = Deletion(profile, query)
            }

        fun deleteHistory() =
            change { profile ->
                store.update(profile) { it.withoutHistory() }
                deletion.value = null
            }

        fun undo(deletion: Deletion) {
            viewModelScope.launch {
                store.update(deletion.profile) { it.withAgain(deletion.query) }
                forget(deletion)
            }
        }

        /** A newer deletion keeps its undo. */
        fun forget(deletion: Deletion) {
            this.deletion.compareAndSet(expect = deletion, update = null)
        }

        // The change is for the profile that the user sees.
        private fun change(block: suspend (ProfileId) -> Unit) {
            val profile = (state.value as? QueryLogState.Content)?.profile ?: return
            viewModelScope.launch { block(profile) }
        }

        private fun log(profile: ProfileId): Flow<QueryLogState> =
            combine(store.log(profile), deletion) { log, deletion ->
                QueryLogState.Content(
                    profile = profile,
                    past = log.past.map(LoggedQuery::Past),
                    saved = log.saved.map(LoggedQuery::Saved),
                    deletion = deletion?.takeIf { it.profile == profile },
                )
            }
    }
