package org.dr460nf1r3.dragoneye.push.work

import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.await
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue
import java.time.Duration
import javax.inject.Inject

/**
 * Each profile has its own queue, and a message waits for the one before it. The work gives up after some attempts,
 * because Alertmanager repeats an alert that still fires.
 */
internal class WorkRefreshQueue
    @Inject
    constructor(
        private val workManager: WorkManager,
    ) : RefreshQueue {
        /** Waits until the work is stored, because Android can end the process when the push service returns. */
        override suspend fun refresh(
            profile: ProfileId,
            message: PushMessage?,
        ) {
            val name = "refresh-${profile.value}"
            val request = requestOf(profile, message)
            workManager.enqueueUniqueWork(name, ExistingWorkPolicy.APPEND_OR_REPLACE, request).await()
        }

        companion object {
            private const val ATTEMPTS = 5
            private val FIRST_WAIT: Duration = Duration.ofSeconds(30)

            fun requestOf(
                profile: ProfileId,
                message: PushMessage?,
            ): OneTimeWorkRequest =
                OneTimeWorkRequestBuilder<RefreshWorker>()
                    .setInputData(RefreshWorker.inputOf(profile, ATTEMPTS, message))
                    .setConstraints(NEEDS_NETWORK)
                    .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, FIRST_WAIT)
                    .build()
        }
    }
