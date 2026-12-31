package org.dr460nf1r3.dragoneye.feature.alerts.feed

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.alerts.SilenceChanges
import org.dr460nf1r3.dragoneye.core.kept.FeedConditions
import org.dr460nf1r3.dragoneye.core.kept.FeedReading
import org.dr460nf1r3.dragoneye.core.kept.KeptAttempt
import org.dr460nf1r3.dragoneye.core.kept.KeptFeed
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed.State
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

private val INTERVAL = 30.seconds

/** The alerts and the silences of one profile. It loads them again while a screen collects them. */
internal class ProfileAlerts
    @Inject
    constructor(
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

        // The profile and the request that the server answered last.
        private var answered: Pair<Profile, Int>? = null

        /** Each value of the [requests] loads the alerts again. */
        fun states(
            profile: Profile,
            requests: StateFlow<Int>,
        ): Flow<State> =
            if (profile.alertmanagerUid == null) {
                flowOf(State.NoAlertmanager)
            } else {
                combine(flow = requests, flow2 = changes.count) { _, _ -> }
                    .flatMapLatest { feed.readings(profile, INTERVAL) }
                    .map { reading ->
                        stateOf(profile, reading, requests.value).also { loaded = it as? State.Loaded }
                    }
            }

        private fun stateOf(
            profile: Profile,
            reading: FeedReading<SilencedAlerts>,
            number: Int,
        ): State {
            val last = reading.last
            val request = profile to number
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
    }
