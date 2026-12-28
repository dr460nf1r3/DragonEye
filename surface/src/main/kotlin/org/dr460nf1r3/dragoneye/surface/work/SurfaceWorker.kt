package org.dr460nf1r3.dragoneye.surface.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import org.dr460nf1r3.dragoneye.surface.surfaces

/** WorkManager stores the name of the class, so a new name breaks the work of an older version of the app. */
internal class SurfaceWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    /** The repeated work comes again by itself, so only a single one has more than one attempt. */
    override suspend fun doWork(): Result {
        val isComplete = applicationContext.surfaces.refresh().refresh()
        val hasAttempts = runAttemptCount + 1 < inputData.getInt(ATTEMPTS, 1)
        return if (!isComplete && hasAttempts) Result.retry() else Result.success()
    }

    companion object {
        const val ATTEMPTS = "attempts"
    }
}
