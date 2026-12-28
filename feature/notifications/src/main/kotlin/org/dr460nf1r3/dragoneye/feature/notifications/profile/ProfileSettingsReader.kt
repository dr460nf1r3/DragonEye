package org.dr460nf1r3.dragoneye.feature.notifications.profile

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.transformLatest
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import javax.inject.Inject

/** Follows the stored state of a profile and asks the phone and Alertmanager for the rest. */
internal class ProfileSettingsReader
    @Inject
    constructor(
        private val store: NotificationStore,
        private val alerts: AlertSource,
        private val push: PushServices,
    ) {
        /** Asks again at each value of [refreshes], and not before the first one. */
        fun settings(
            profile: Profile,
            refreshes: Flow<Int>,
        ): Flow<ProfileSettings> =
            combine(
                flow = store.state(profile.id),
                flow2 = refreshes.mapLatest { push.distributors() },
                flow3 = receivers(profile, refreshes),
            ) { state, distributors, receivers ->
                ProfileSettings(
                    name = profile.name,
                    hasRelay = profile.relayUrl != null,
                    status = profile.pushStatus(state),
                    choice = state.choice,
                    ways = push.ways,
                    distributors = distributors,
                    pollingMinutes = state.pollingMinutes,
                    receivers = receivers,
                    chosenReceivers = state.receivers,
                    matchers = state.matchers,
                    account = state.account.takeIf { profile.relayUrl != null },
                )
            }

        // The list stays on the screen while it loads again.
        private fun receivers(
            profile: Profile,
            refreshes: Flow<Int>,
        ): Flow<Receivers> =
            flow {
                var last: Receivers = Receivers.Loading
                emitAll(
                    refreshes.transformLatest {
                        if (last !is Receivers.Loaded) emit(Receivers.Loading)
                        last = load(profile)
                        emit(last)
                    },
                )
            }

        private suspend fun load(profile: Profile): Receivers =
            when (val answer = alerts.receivers(profile)) {
                is Outcome.Success -> Receivers.Loaded(answer.value)
                is Outcome.Failure -> Receivers.Failed(answer.error)
            }
    }
