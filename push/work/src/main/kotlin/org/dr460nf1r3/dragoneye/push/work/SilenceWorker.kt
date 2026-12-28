package org.dr460nf1r3.dragoneye.push.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.hilt.android.EntryPointAccessors
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

private const val PROFILE = "profile"
private const val ATTEMPTS = "attempts"

/** Reads only the silences of one profile. WorkManager stores the name of the class, as for [RefreshWorker]. */
internal class SilenceWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    /** The work that waits for this one must also run after the last attempt, so that one is a success. */
    override suspend fun doWork(): Result {
        val app = EntryPointAccessors.fromApplication<NotificationWork>(applicationContext)
        val profile = app.wantedProfile(inputData.getString(PROFILE))
        val hasFailed = profile != null && app.silences().refresh(profile) is Outcome.Failure
        val hasAttempts = runAttemptCount + 1 < inputData.getInt(ATTEMPTS, 1)
        return if (hasFailed && hasAttempts) Result.retry() else Result.success()
    }

    companion object {
        fun inputOf(
            profile: ProfileId,
            attempts: Int,
        ): Data = workDataOf(PROFILE to profile.value, ATTEMPTS to attempts)
    }
}
