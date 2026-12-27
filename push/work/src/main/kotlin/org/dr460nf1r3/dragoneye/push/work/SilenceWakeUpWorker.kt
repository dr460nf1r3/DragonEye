package org.dr460nf1r3.dragoneye.push.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.hilt.android.EntryPointAccessors
import org.dr460nf1r3.dragoneye.core.model.ProfileId

private const val PROFILE = "profile"

/**
 * Starts a [SilenceWorker] at the moment for which it waited. It does not read the silences itself, because that sets
 * the next moment, and the new work would stop this one while it runs.
 */
internal class SilenceWakeUpWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val app = EntryPointAccessors.fromApplication<NotificationWork>(applicationContext)
        inputData.getString(PROFILE)?.let { app.queue().refreshSilences(ProfileId(it)) }
        return Result.success()
    }

    companion object {
        fun inputOf(profile: ProfileId): Data = workDataOf(PROFILE to profile.value)
    }
}
