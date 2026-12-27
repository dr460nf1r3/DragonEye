package org.dr460nf1r3.dragoneye.push.work

import androidx.work.BackoffPolicy
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.await
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue
import org.dr460nf1r3.dragoneye.core.notify.RefreshScope
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/**
 * Each profile has its own queue, and a refresh waits for the one before it. The work gives up after some attempts,
 * because `AlertNotifier` keeps the alerts of a failed refresh for the next one.
 */
internal class WorkRefreshQueue
    @Inject
    constructor(
        private val workManager: WorkManager,
        private val clock: Clock,
    ) : RefreshQueue {
        /** Waits until the work is stored, because Android can end the process when the push service returns. */
        override suspend fun refresh(
            profile: ProfileId,
            scope: RefreshScope,
        ) {
            val name = "refresh-${profile.value}"
            val request = requestOf(profile, scope)
            workManager.enqueueUniqueWork(name, ExistingWorkPolicy.APPEND_OR_REPLACE, request).await()
        }

        override suspend fun refreshSilences(profile: ProfileId) {
            val request = silenceRequestOf(profile)
            val name = "silences-${profile.value}"
            workManager.enqueueUniqueWork(name, ExistingWorkPolicy.APPEND_OR_REPLACE, request).await()
        }

        override suspend fun refreshSilencesAt(
            profile: ProfileId,
            moment: Instant?,
        ) {
            val name = "silence-end-${profile.value}"
            if (moment == null) {
                workManager.cancelUniqueWork(name).await()
            } else {
                val request =
                    OneTimeWorkRequestBuilder<SilenceWakeUpWorker>()
                        .setInputData(SilenceWakeUpWorker.inputOf(profile))
                        .setInitialDelay(Duration.between(clock.instant(), moment))
                        .build()
                workManager.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, request).await()
            }
        }

        companion object {
            private const val ATTEMPTS = 5
            private val FIRST_WAIT: Duration = Duration.ofSeconds(30)

            fun requestOf(
                profile: ProfileId,
                scope: RefreshScope,
            ): OneTimeWorkRequest =
                OneTimeWorkRequestBuilder<RefreshWorker>().urgent(RefreshWorker.inputOf(profile, ATTEMPTS, scope))

            fun silenceRequestOf(profile: ProfileId): OneTimeWorkRequest =
                OneTimeWorkRequestBuilder<SilenceWorker>().urgent(SilenceWorker.inputOf(profile, ATTEMPTS))

            private fun OneTimeWorkRequest.Builder.urgent(input: Data): OneTimeWorkRequest =
                setInputData(input)
                    .setConstraints(NEEDS_NETWORK)
                    .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, FIRST_WAIT)
                    .build()
        }
    }
