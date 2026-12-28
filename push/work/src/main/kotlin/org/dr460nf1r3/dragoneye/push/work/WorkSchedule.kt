package org.dr460nf1r3.dragoneye.push.work

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue
import org.dr460nf1r3.dragoneye.core.notify.RefreshScope
import org.dr460nf1r3.dragoneye.core.notify.pollingPeriod
import java.time.Duration
import javax.inject.Inject

/**
 * The work that repeats: the polling of each profile without a relay, and the registration of the phone. The policy
 * `UPDATE` keeps the time of the last run, so a start of the app does not begin a period again.
 */
class WorkSchedule
    @Inject
    internal constructor(
        private val workManager: WorkManager,
        private val profiles: ProfileStore,
        private val store: NotificationStore,
        private val queue: RefreshQueue,
    ) {
        /** Call it one time at the start of the process. It follows the profiles until the [scope] ends. */
        fun start(scope: CoroutineScope) {
            scope.launch {
                repeatRegistration()
                pollingPeriods().distinctUntilChanged().collect(::poll)
            }
            scope.launch { profilesAfterSilenceRules().collect { all -> all.forEach { queue.refreshSilences(it.id) } } }
        }

        private fun profilesAfterSilenceRules(): Flow<List<Profile>> =
            store.rules
                .map { it.silences }
                .distinctUntilChanged()
                .drop(1)
                .map { profiles.profiles.first() }

        @OptIn(ExperimentalCoroutinesApi::class)
        private fun pollingPeriods(): Flow<Map<ProfileId, Duration>> =
            profiles.profiles.flatMapLatest { all ->
                if (all.isEmpty()) {
                    flowOf(emptyMap())
                } else {
                    combine(all.map(::pollingPeriod)) { it.filterNotNull().toMap() }
                }
            }

        private fun pollingPeriod(profile: Profile): Flow<Pair<ProfileId, Duration>?> =
            store.state(profile.id).map { state -> profile.pollingPeriod(state)?.let { profile.id to it } }

        private suspend fun poll(periods: Map<ProfileId, Duration>) {
            val names = periods.keys.map(::pollingName).toSet()
            workManager
                .getWorkInfosByTagFlow(POLLING)
                .first()
                .filter { work -> work.tags.none(names::contains) }
                .forEach { workManager.cancelWorkById(it.id).await() }
            periods.forEach { (profile, period) -> poll(profile, period) }
        }

        private suspend fun poll(
            profile: ProfileId,
            period: Duration,
        ) {
            val name = pollingName(profile)
            val request =
                PeriodicWorkRequestBuilder<RefreshWorker>(period)
                    .setInputData(RefreshWorker.inputOf(profile, attempts = 1, RefreshScope.Everything()))
                    .setConstraints(NEEDS_NETWORK)
                    .addTag(POLLING)
                    .addTag(name)
                    .build()
            workManager.enqueueUniquePeriodicWork(name, ExistingPeriodicWorkPolicy.UPDATE, request).await()
        }

        private suspend fun repeatRegistration() {
            val request =
                PeriodicWorkRequestBuilder<RegistrationWorker>(Duration.ofDays(1))
                    .setConstraints(NEEDS_NETWORK)
                    .build()
            workManager.enqueueUniquePeriodicWork(REGISTRATION, ExistingPeriodicWorkPolicy.UPDATE, request).await()
        }

        private fun pollingName(profile: ProfileId) = "$POLLING-${profile.value}"

        private companion object {
            const val POLLING = "polling"
            const val REGISTRATION = "registration"
        }
    }
