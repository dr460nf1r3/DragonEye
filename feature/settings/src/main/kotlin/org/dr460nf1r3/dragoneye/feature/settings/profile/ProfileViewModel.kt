package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.StorageKey
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION

private const val PROMETHEUS = "prometheus"
private const val ALERTMANAGER = "alertmanager"
private const val LOKI = "loki"

@HiltViewModel(assistedFactory = ProfileViewModel.Factory::class)
class ProfileViewModel
    @AssistedInject
    constructor(
        @Assisted id: String,
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        private val catalog: DashboardCatalog,
        private val storageKey: StorageKey,
    ) : ViewModel() {
        private val id = ProfileId(id)
        private val profile = profiles.profiles.map { list -> list.find { it.id == this.id } }
        private val attempt = MutableStateFlow(0)
        private val work = MutableStateFlow(Work())

        val state: StateFlow<ProfileState> =
            combine(
                flow = profile,
                flow2 = profiles.active,
                flow3 = access(),
                flow4 = sources(),
                flow5 = work,
            ) { profile, active, access, sources, work ->
                when {
                    profile == null -> {
                        ProfileState.Deleted
                    }

                    work.isBusy -> {
                        ProfileState.Loading
                    }

                    else -> {
                        ProfileState.Content(
                            profile = profile,
                            isActive = active?.id == profile.id,
                            session = access.session,
                            isKeyMissing = access.isKeyMissing,
                            sources = sources,
                            problem = work.problem,
                        )
                    }
                }
            }.stateIn(viewModelScope, KEEP_FOR_ROTATION, ProfileState.Loading)

        fun activate() {
            viewModelScope.launch { profiles.activate(id) }
        }

        fun signOut() {
            whileBusy { (sessions.signOut(id) as? Outcome.Failure)?.error }
        }

        fun delete() {
            whileBusy {
                sessions.signOut(id)
                profiles.delete(id)
                null
            }
        }

        /** Reads the login again at once, because the user waits for it. */
        fun replaceKey() {
            whileBusy {
                val problem = (storageKey.replaceMissing() as? Outcome.Failure)?.error
                attempt.update { it + 1 }
                problem
            }
        }

        fun reloadSources() {
            attempt.update { it + 1 }
        }

        internal fun change(choice: ProfileAction.Change) {
            viewModelScope.launch { change(choice::applyTo) }
        }

        // The app can close this screen with the session, and the action must end nevertheless. The shell then tells
        // what is left on the phone.
        private fun whileBusy(action: suspend () -> StackError?) {
            viewModelScope.launch {
                work.value = Work(isBusy = true)
                work.value = Work(problem = withContext(NonCancellable) { action() })
            }
        }

        private suspend fun change(edit: (Profile) -> Profile) {
            val problem = (profiles.update(id, edit) as? Outcome.Failure)?.error
            work.update { it.copy(problem = problem) }
        }

        private fun access(): Flow<Access> =
            combine(attempt.flatMapLatest { sessions.state(id) }, storageKey.missing) { session, isMissing ->
                Access(session, isKeyMissing = isMissing && session is SessionState.Unreadable)
            }

        // Loads again when the session or the server changes, but not when the user chooses a data source.
        private fun sources(): Flow<SourcesState> {
            val readable =
                combine(
                    profile
                        .filterNotNull()
                        .distinctUntilChangedBy { it.withoutSources() },
                    sessions.state(id).map { it is SessionState.SignedIn }.distinctUntilChanged(),
                    attempt,
                ) { profile, isSignedIn, _ -> profile.takeIf { isSignedIn } }
            return flow {
                emit(SourcesState.Loading)
                emitAll(
                    readable.transformLatest { profile ->
                        if (profile == null) {
                            emit(SourcesState.SignedOut)
                        } else {
                            emit(SourcesState.Loading)
                            emit(load(profile))
                        }
                    },
                )
            }
        }

        private suspend fun load(profile: Profile): SourcesState =
            when (val answer = catalog.dataSources(profile)) {
                is Outcome.Failure -> {
                    SourcesState.Failed(answer.error)
                }

                is Outcome.Success -> {
                    answer.value.toChoice().also { sources -> change { it.withMetrics(sources).withLogs(sources) } }
                }
            }

        private data class Access(
            val session: SessionState,
            val isKeyMissing: Boolean,
        )

        private data class Work(
            val isBusy: Boolean = false,
            val problem: StackError? = null,
        )

        @AssistedFactory
        fun interface Factory {
            fun create(id: String): ProfileViewModel
        }
    }

internal fun List<DataSource>.toChoice(): SourcesState.Loaded =
    SourcesState.Loaded(
        prometheus = filter { it.type == PROMETHEUS },
        alertmanager = filter { it.type == ALERTMANAGER },
        loki = filter { it.type == LOKI },
    )

internal fun Profile.withoutSources(): Profile =
    copy(prometheusUid = "", alertmanagerUid = null, lokiUid = null, isLokiDeclined = false, feedHosts = emptySet())

// A profile without a Prometheus data source is new, so the user did not choose anything yet.
internal fun Profile.withMetrics(sources: SourcesState.Loaded): Profile =
    if (prometheusUid.isEmpty()) {
        copy(
            prometheusUid =
                sources.prometheus
                    .proposal()
                    ?.uid
                    .orEmpty(),
            alertmanagerUid = sources.alertmanager.proposal()?.uid,
        )
    } else {
        this
    }

// Loki has its own condition, because a profile from before the logs already has a Prometheus data source.
internal fun Profile.withLogs(sources: SourcesState.Loaded): Profile =
    if (lokiUid == null && !isLokiDeclined) copy(lokiUid = sources.loki.proposal()?.uid) else this

internal fun List<DataSource>.proposal(): DataSource? = find { it.isDefault } ?: firstOrNull()
