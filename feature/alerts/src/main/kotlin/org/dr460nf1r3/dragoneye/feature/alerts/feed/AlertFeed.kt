package org.dr460nf1r3.dragoneye.feature.alerts.feed

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.kept.FeedConditions
import org.dr460nf1r3.dragoneye.core.kept.FeedReading
import org.dr460nf1r3.dragoneye.core.kept.KeptAttempt
import org.dr460nf1r3.dragoneye.core.kept.KeptFeed
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import java.time.Instant
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

private val INTERVAL = 30.seconds

/** The alerts and the silences of the active profile. It loads them again while a screen collects them. */
internal class AlertFeed
    @Inject
    constructor(
        private val own: OwnProfile,
        reader: AlertReader,
        private val changes: SilenceChanges,
        private val conditions: FeedConditions,
    ) {
        /** Null until the first alerts are there. */
        var loaded: State.Loaded? = null
            private set

        private val feed =
            KeptFeed(
                conditions = conditions,
                attempt =
                    KeptAttempt(
                        clock = conditions.clock,
                        kept = reader::kept,
                        complete = reader::complete,
                        read = reader::read,
                    ),
            )
        private val requests = MutableStateFlow(0)

        // The profile and the request that the server answered last.
        private var answered: Pair<Profile, Int>? = null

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
                    combine(flow = requests, flow2 = changes.count) { _, _ -> }
                        .flatMapLatest { feed.readings(profile, INTERVAL) }
                        .map { reading -> stateOf(profile, reading).also { loaded = it as? State.Loaded } }
                }
            }

        private fun stateOf(
            profile: Profile,
            reading: FeedReading<SilencedAlerts>,
        ): State {
            val last = reading.last
            val request = profile to requests.value
            if (!reading.isLoading) answered = request
            return if (last != null) {
                State.Loaded(
                    profile = profile,
                    alerts = last.value.alerts,
                    time = DataTime(last.readAt, isOutdated = reading.problem != null),
                    now = conditions.clock.instant(),
                    silences = last.value.silences,
                    isRefreshing = answered != request,
                    problem = reading.problem ?: last.value.problem,
                )
            } else {
                reading.problem?.let(State::Failed) ?: State.Loading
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
                /** The time of the [alerts]. */
                val time: DataTime,
                val now: Instant,
                val silences: Map<SilenceId, Silence> = emptyMap(),
                val isRefreshing: Boolean = false,
                /** Why the last refresh failed, or why the [silences] are older than the [alerts]. */
                val problem: StackError? = null,
            ) : State
        }
    }
