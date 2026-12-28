package org.dr460nf1r3.dragoneye.push.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.hilt.android.EntryPointAccessors
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.RefreshScope

/**
 * Makes the notifications of one profile equal to its alerts and its silences. WorkManager stores the name of the
 * class, so a new name breaks the work that an older version of the app has left.
 */
internal class RefreshWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    /** It also succeeds after the last attempt, because WorkManager ends each work that waits for a failed one. */
    override suspend fun doWork(): Result {
        val hasAttempts = runAttemptCount + 1 < inputData.getInt(ATTEMPTS, 1)
        return if (refresh() is Outcome.Failure && hasAttempts) Result.retry() else Result.success()
    }

    private suspend fun refresh(): Outcome<Unit> {
        val app = EntryPointAccessors.fromApplication<NotificationWork>(applicationContext)
        val scope = RefreshScope.parse(inputData.getString(SCOPE).orEmpty())
        val profile = app.wantedProfile(inputData.getString(PROFILE)) ?: return Outcome.Success(Unit)
        return app.notifier().refresh(profile, scope).also { if (it is Outcome.Success) app.refreshSilences(profile) }
    }

    // Another attempt of this work would repeat the sound of the alerts, so the silences get their own one.
    private suspend fun NotificationWork.refreshSilences(profile: Profile) {
        if (silences().refresh(profile) is Outcome.Failure) queue().refreshSilences(profile.id)
    }

    companion object {
        private const val PROFILE = "profile"
        private const val SCOPE = "scope"
        private const val ATTEMPTS = "attempts"

        fun inputOf(
            profile: ProfileId,
            attempts: Int,
            scope: RefreshScope,
        ): Data = workDataOf(PROFILE to profile.value, SCOPE to scope.toJson(), ATTEMPTS to attempts)
    }
}
