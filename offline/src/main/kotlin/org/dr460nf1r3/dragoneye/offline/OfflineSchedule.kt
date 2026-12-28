package org.dr460nf1r3.dragoneye.offline

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.await
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.kept.OfflineStore
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.kept.RefreshInterval
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import javax.inject.Inject

/**
 * The work of each profile that wants a refresh in the background. It exists only while the profile has a login and a
 * starred dashboard. The policy `UPDATE` keeps the time of the last run, so a start of the app does not begin a period
 * again.
 */
class OfflineSchedule
    @Inject
    internal constructor(
        @param:ApplicationContext private val context: Context,
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        private val store: OfflineStore,
    ) {
        // Not a parameter, because a provider of WorkManager for the whole app is in the module of the notifications.
        private val workManager get() = WorkManager.getInstance(context)

        /** Follows the choices of the user until the caller ends. */
        suspend fun follow() {
            plans().distinctUntilChanged().collect { all ->
                val plans = all.filterNotNull()
                cancelAllExcept(plans.map { it.workName }.toSet())
                plans.forEach { repeat(it) }
            }
        }

        // Null for each profile that wants no work, so a new profile also starts a look for work that is left over.
        @OptIn(ExperimentalCoroutinesApi::class)
        private fun plans(): Flow<List<Plan?>> =
            profiles.profiles.flatMapLatest { all ->
                if (all.isEmpty()) flowOf(emptyList()) else combine(all.map { planOf(it.id) }) { it.toList() }
            }

        private fun planOf(profile: ProfileId): Flow<Plan?> =
            combine(store.enabled, store.state(profile), sessions.state(profile)) { isOn, state, session ->
                val isPossible = isOn && state.hasStars && session is SessionState.SignedIn
                state.interval?.takeIf { isPossible }?.let { Plan(profile, it, state.constraints()) }
            }

        private suspend fun cancelAllExcept(names: Set<String>) {
            workManager
                .getWorkInfosByTagFlow(TAG)
                .first()
                .filter { it.isAlive && it.tags.none(names::contains) }
                .forEach { workManager.cancelWorkById(it.id).await() }
        }

        private suspend fun repeat(plan: Plan) {
            val request =
                PeriodicWorkRequestBuilder<OfflineWorker>(plan.interval.length)
                    .setInputData(OfflineWorker.inputOf(plan.profile))
                    .setConstraints(plan.constraints)
                    .addTag(TAG)
                    .addTag(plan.workName)
                    .build()
            workManager.enqueueUniquePeriodicWork(plan.workName, ExistingPeriodicWorkPolicy.UPDATE, request).await()
        }

        private data class Plan(
            val profile: ProfileId,
            val interval: RefreshInterval,
            val constraints: Constraints,
        ) {
            val workName: String = nameOf(profile)
        }

        internal companion object {
            private const val TAG = "offline"

            fun nameOf(profile: ProfileId): String = "$TAG-${profile.value}"
        }
    }

internal val WorkInfo.isAlive: Boolean get() = !state.isFinished

internal fun ProfileOffline.constraints(): Constraints =
    Constraints
        .Builder()
        .setRequiredNetworkType(if (isUnmeteredOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
        .setRequiresCharging(isChargingOnly)
        .build()
