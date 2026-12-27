package org.dr460nf1r3.dragoneye.surface.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import org.dr460nf1r3.dragoneye.surface.surfaces

/** Draws the widgets when their values become stale, also if no refresh can run because there is no network. */
internal class RedrawWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        applicationContext.surfaces.display().redraw()
        return Result.success()
    }
}
