package org.dr460nf1r3.dragoneye.update

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.android.EntryPointAccessors

/** A failed check waits for the next day, so the work itself never fails. */
internal class UpdateWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        EntryPointAccessors.fromApplication<UpdateWork>(applicationContext).check().run()
        return Result.success()
    }
}
