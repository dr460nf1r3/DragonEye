package org.dr460nf1r3.dragoneye.surface.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.surface.SurfaceWork
import java.time.Duration
import javax.inject.Inject

/** Each kind of work exists one time for all surfaces. */
internal class WorkSurfaceQueue
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : SurfaceWork {
        // Not a parameter, because a provider of WorkManager for the whole app is in the module of the notifications.
        private val workManager get() = WorkManager.getInstance(context)

        override suspend fun repeat(isNeeded: Boolean) {
            if (isNeeded) {
                val request =
                    PeriodicWorkRequestBuilder<SurfaceWorker>(PERIOD).setConstraints(ONLINE).build()
                workManager.enqueueUniquePeriodicWork(REPEATED, ExistingPeriodicWorkPolicy.UPDATE, request).await()
            } else {
                listOf(REPEATED, SINGLE, REDRAW).forEach { workManager.cancelUniqueWork(it).await() }
            }
        }

        /** A new call wins, because the user waits for it and the old one can be in the pause after a failure. */
        override suspend fun refreshNow() {
            val request =
                OneTimeWorkRequestBuilder<SurfaceWorker>()
                    .setInputData(workDataOf(SurfaceWorker.ATTEMPTS to MOST_ATTEMPTS))
                    .setConstraints(ONLINE)
                    .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, FIRST_PAUSE)
                    .build()
            workManager.enqueueUniqueWork(SINGLE, ExistingWorkPolicy.REPLACE, request).await()
        }

        override suspend fun redrawAfter(wait: Duration) {
            val request = OneTimeWorkRequestBuilder<RedrawWorker>().setInitialDelay(wait).build()
            workManager.enqueueUniqueWork(REDRAW, ExistingWorkPolicy.REPLACE, request).await()
        }

        internal companion object {
            const val REPEATED = "surface-refresh"
            const val SINGLE = "surface-refresh-now"
            const val REDRAW = "surface-redraw"
            private const val MOST_ATTEMPTS = 3
            private val PERIOD: Duration = Duration.ofMinutes(15)
            private val FIRST_PAUSE: Duration = Duration.ofSeconds(30)
            private val ONLINE = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        }
    }
