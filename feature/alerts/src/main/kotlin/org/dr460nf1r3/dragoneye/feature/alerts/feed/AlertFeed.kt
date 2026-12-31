package org.dr460nf1r3.dragoneye.feature.alerts.feed

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import java.time.Instant
import javax.inject.Inject

/** The alerts and the silences of the active profile. */
internal class AlertFeed
    @Inject
    constructor(
        private val own: OwnProfile,
        private val alerts: ProfileAlerts,
    ) : ShownAlerts {
        private val requests = MutableStateFlow(0)

        /** Each value is a request of the user, not a refresh by the clock. */
        val refreshes: Flow<Int> = requests

        override fun alertsOf(profile: ProfileId): State.Loaded? = alerts.loaded?.takeIf { it.profile.id == profile }

        override suspend fun hasOwner(profile: ProfileId): Boolean = own.current()?.id == profile

        fun refresh() {
            requests.update { it + 1 }
        }

        fun states(): Flow<State> =
            own.profile.flatMapLatest { profile ->
                if (profile == null) flowOf(State.NoProfile) else alerts.states(profile, requests)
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
