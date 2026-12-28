package org.dr460nf1r3.dragoneye.feature.silences.list

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.kept.silences
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.kept.KeptAttempt
import org.dr460nf1r3.dragoneye.core.kept.KeptFeed
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlin.time.Duration.Companion.minutes

/** The silences of the active profile, from the server or from the phone. */
internal class SilenceFeed
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        control: SilenceControl,
        store: KeptStore,
        network: DeviceNetwork,
        private val clock: Clock,
    ) {
        private val feed =
            KeptFeed<List<Silence>>(
                network = network,
                attempt = KeptAttempt(clock, kept = { store.silences(it) }, read = control::silences),
            )

        /** Loads the silences again after each value of the [requests]. */
        fun states(requests: Flow<Any>): Flow<SilenceListState> =
            profiles.active.distinctUntilChanged().flatMapLatest { profile ->
                when {
                    profile == null -> flowOf(SilenceListState.NoProfile)
                    profile.alertmanagerUid == null -> flowOf(SilenceListState.NoAlertmanager)
                    else -> contents(profile, requests)
                }
            }

        // A kept silence can end while the user looks at it.
        private fun contents(
            profile: Profile,
            requests: Flow<Any>,
        ): Flow<SilenceListState> {
            val readings =
                sessions.state(profile.id).combine(requests, ::Pair).flatMapLatest { feed.readings(profile) }
            return readings.combine(minutes()) { reading, now -> reading.toState(now) }
        }

        private fun minutes(): Flow<Instant> =
            flow {
                while (true) {
                    emit(clock.instant())
                    delay(1.minutes)
                }
            }
    }
