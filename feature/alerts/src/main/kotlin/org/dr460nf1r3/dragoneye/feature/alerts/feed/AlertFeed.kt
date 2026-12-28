package org.dr460nf1r3.dragoneye.feature.alerts.feed

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.current
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

private val INTERVAL = 30.seconds

/** The alerts and the silences of the active profile. It loads them again while a screen collects them. */
internal class AlertFeed
    @Inject
    constructor(
        private val own: OwnProfile,
        private val sessions: Sessions,
        private val source: AlertSource,
        private val silences: SilenceControl,
        private val changes: SilenceChanges,
        private val clock: Clock,
    ) {
        private val requests = MutableStateFlow(0)
        private var answered = 0

        /** Null until the first alerts are there. */
        var loaded: State.Loaded? = null
            private set

        /** Each value is a request of the user, not a refresh by the clock. */
        val refreshes: Flow<Int> = requests

        /** False when another user can have the profile of the [loaded] alerts. */
        suspend fun hasOwner(): Boolean = own.current() != null

        fun refresh() {
            requests.update { it + 1 }
        }

        fun states(): Flow<State> =
            own.profile.flatMapLatest { profile ->
                if (profile == null) {
                    flowOf(State.NoProfile)
                } else if (profile.alertmanagerUid == null) {
                    flowOf(State.NoAlertmanager)
                } else {
                    val session = sessions.state(profile.id).map { it is SessionState.SignedIn }.distinctUntilChanged()
                    combine(flow = session, flow2 = requests, flow3 = changes.count, transform = ::Triple)
                        .flatMapLatest { load(profile) }
                }
            }

        private fun load(profile: Profile): Flow<State> =
            flow {
                val before = loaded?.takeIf { it.profile == profile }
                emit(before?.copy(isRefreshing = requests.value != answered) ?: State.Loading)
                while (true) {
                    val state = read(profile)
                    loaded = state as? State.Loaded
                    answered = requests.value
                    emit(state)
                    delay(INTERVAL)
                }
            }

        private suspend fun read(profile: Profile): State =
            coroutineScope {
                val alerts = async { source.alerts(profile) }
                val silences = async { silences.silences(profile) }
                val before = loaded?.takeIf { it.profile == profile }
                when (val answer = alerts.await()) {
                    is Outcome.Failure -> {
                        before.failed(answer.error).also { silences.cancel() }
                    }

                    is Outcome.Success -> {
                        loaded(
                            profile = profile,
                            alerts = answer.value,
                            silences = silences.await(),
                            before = before,
                        )
                    }
                }
            }

        private fun State.Loaded?.failed(error: StackError): State =
            if (this == null || error == StackError.SignedOut) {
                State.Failed(error)
            } else {
                copy(problem = error, now = clock.instant(), isRefreshing = false)
            }

        private fun loaded(
            profile: Profile,
            alerts: List<Alert>,
            silences: Outcome<List<Silence>>,
            before: State.Loaded?,
        ): State.Loaded {
            val now = clock.instant()
            val state = State.Loaded(profile = profile, alerts = alerts, updatedAt = now, now = now)
            return when (silences) {
                is Outcome.Success -> state.copy(silences = silences.value.associateBy(Silence::id))
                is Outcome.Failure -> state.copy(silences = before?.silences.orEmpty(), problem = silences.error)
            }
        }

        internal sealed interface State {
            data object Loading : State

            data object NoProfile : State

            data object NoAlertmanager : State

            data class Failed(
                val error: StackError,
            ) : State

            data class Loaded(
                val profile: Profile,
                val alerts: List<Alert>,
                /** The time of the [alerts]. It is before [now] if the last refresh failed. */
                val updatedAt: Instant,
                val now: Instant,
                val silences: Map<SilenceId, Silence> = emptyMap(),
                val isRefreshing: Boolean = false,
                val problem: StackError? = null,
            ) : State
        }
    }
