package org.dr460nf1r3.dragoneye.offline

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.hilt.android.EntryPointAccessors
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** WorkManager stores the name of the class, so a new name breaks the work of an older version of the app. */
internal class OfflineWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    /** It always succeeds, because the next period comes by itself and a server with a problem gets no more load. */
    override suspend fun doWork(): Result {
        val app = EntryPointAccessors.fromApplication<OfflineWork>(applicationContext)
        inputData.getString(PROFILE)?.let { app.offlineRefresh().run(ProfileId(it)) }
        return Result.success()
    }

    companion object {
        private const val PROFILE = "profile"

        fun inputOf(profile: ProfileId): Data = workDataOf(PROFILE to profile.value)
    }
}
