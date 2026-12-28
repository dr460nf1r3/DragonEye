package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.core.query.log.withoutHistory
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import javax.inject.Inject

@HiltViewModel
internal class QueryLogViewModel
    @Inject
    constructor(
        private val own: OwnProfile,
        private val store: QueryLogStore,
    ) : ViewModel() {
        private val deletion = MutableStateFlow<Deletion?>(null)
        private val refusal = MutableStateFlow<Refusal?>(null)
        private var refusals = 0

        val state: StateFlow<QueryLogState> =
            own.profile
                .map { it?.id }
                .distinctUntilChanged()
                .flatMapLatest { it?.let(::log) ?: flowOf(QueryLogState.NoProfile) }
                .stateIn(
                    scope = viewModelScope,
                    started = KEEP_FOR_ROTATION,
                    initialValue = QueryLogState.Loading,
                )

        fun delete(query: LoggedQuery) = change(undo = { profile -> Deletion(profile, query) }) { it.without(query) }

        fun deleteHistory() = change(undo = { null }) { it.withoutHistory() }

        fun undo(deletion: Deletion) =
            write {
                val again = store.update(deletion.profile) { it.withAgain(deletion.query) }
                val rest =
                    (again as? Outcome.Failure)?.let {
                        deletion.copy(problem = it.error, attempts = deletion.attempts + 1)
                    }
                this@QueryLogViewModel.deletion.compareAndSet(expect = deletion, update = rest)
            }

        /** A newer deletion keeps its undo. */
        fun forget(deletion: Deletion) {
            this.deletion.compareAndSet(expect = deletion, update = null)
        }

        fun forgetRefusal() {
            refusal.value = null
        }

        // Another user of the profile must not get back what the last one deleted.
        private fun write(block: suspend () -> Unit) {
            viewModelScope.launch { if (own.current() != null) block() }
        }

        // The change is for the profile that the user sees.
        private fun change(
            undo: (ProfileId) -> Deletion?,
            change: (QueryLog) -> QueryLog,
        ) {
            val profile = (state.value as? QueryLogState.Content)?.profile ?: return
            write {
                when (val written = store.update(profile, change)) {
                    is Outcome.Failure -> {
                        refusals++
                        refusal.value = Refusal(written.error, refusals)
                    }

                    is Outcome.Success -> {
                        refusal.value = null
                        deletion.value = undo(profile)
                    }
                }
            }
        }

        private fun log(profile: ProfileId): Flow<QueryLogState> =
            combine(store.log(profile), deletion, refusal) { log, deletion, refusal ->
                QueryLogState.Content(
                    profile = profile,
                    past = log.past.map(LoggedQuery::Past),
                    saved = log.saved.map(LoggedQuery::Saved),
                    deletion = deletion,
                    refusal = refusal,
                )
            }
    }
