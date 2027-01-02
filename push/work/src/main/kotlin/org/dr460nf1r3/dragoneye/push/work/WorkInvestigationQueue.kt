package org.dr460nf1r3.dragoneye.push.work

import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.await
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.InvestigationQueue
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import java.time.Duration
import javax.inject.Inject

/** Each alert group has its own work, which is not the one of a refresh, so neither waits for the other. */
internal class WorkInvestigationQueue
    @Inject
    constructor(
        private val workManager: WorkManager,
    ) : InvestigationQueue {
        override suspend fun investigate(
            profile: ProfileId,
            group: NotificationKey,
        ) {
            val request = requestOf(profile, group)
            workManager.enqueueUniqueWork(nameOf(profile, group), ExistingWorkPolicy.REPLACE, request).await()
        }

        override suspend fun cancel(
            profile: ProfileId,
            group: NotificationKey,
        ) {
            workManager.cancelUniqueWork(nameOf(profile, group)).await()
        }

        /**
         * Starts the [attempt] in a new work after the one that runs now, because WorkManager decides the wait of a
         * repeated work by itself. If the running work is cancelled, `APPEND` also cancels the new one.
         */
        suspend fun repeat(
            profile: ProfileId,
            group: NotificationKey,
            attempt: Int,
            wait: Duration,
        ) {
            val request = builderOf(profile, group, attempt).setInitialDelay(wait).build()
            workManager.enqueueUniqueWork(nameOf(profile, group), ExistingWorkPolicy.APPEND, request).await()
        }

        companion object {
            const val ATTEMPTS = 3
            private val FIRST_WAIT: Duration = Duration.ofSeconds(30)

            /** The wait after the [attempt]. The first one has the number 1. */
            fun waitAfter(attempt: Int): Duration = FIRST_WAIT.multipliedBy(attempt.toLong())

            fun requestOf(
                profile: ProfileId,
                group: NotificationKey,
            ): OneTimeWorkRequest =
                builderOf(profile, group, attempt = 1)
                    .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                    .build()

            private fun builderOf(
                profile: ProfileId,
                group: NotificationKey,
                attempt: Int,
            ): OneTimeWorkRequest.Builder =
                OneTimeWorkRequestBuilder<InvestigationWorker>()
                    .setInputData(InvestigationWorker.inputOf(profile, group, attempt))
                    .setConstraints(NEEDS_NETWORK)
                    .setBackoffCriteria(BackoffPolicy.LINEAR, waitAfter(attempt))

            private fun nameOf(
                profile: ProfileId,
                group: NotificationKey,
            ) = "investigation-${profile.value}-${group.value}"
        }
    }
