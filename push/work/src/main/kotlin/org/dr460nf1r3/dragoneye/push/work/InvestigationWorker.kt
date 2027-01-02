package org.dr460nf1r3.dragoneye.push.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.hilt.android.EntryPointAccessors
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.InvestigationEnd
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey

private const val PROFILE = "profile"
private const val GROUP = "group"
private const val FIRST_ATTEMPT = "attempt"

/**
 * Gets a verdict for one alert group. WorkManager stores the name of the class, as for [RefreshWorker]. An attempt that
 * Android stopped counts too.
 */
internal class InvestigationWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val app = EntryPointAccessors.fromApplication<NotificationWork>(applicationContext)
        val group = NotificationKey(inputData.getString(GROUP).orEmpty())
        val profile = app.wantedProfile(inputData.getString(PROFILE)) ?: return Result.success()
        val attempt = inputData.getInt(FIRST_ATTEMPT, 1) + runAttemptCount
        val isLast = attempt >= WorkInvestigationQueue.ATTEMPTS
        val end = app.investigations().investigate(profile, group, isLast)
        val wait = (end as? InvestigationEnd.Again)?.after
        return when {
            end == InvestigationEnd.Done || isLast -> {
                Result.success()
            }

            wait == null || wait <= WorkInvestigationQueue.waitAfter(attempt) -> {
                Result.retry()
            }

            else -> {
                WorkInvestigationQueue(WorkManager.getInstance(applicationContext))
                    .repeat(profile = profile.id, group = group, attempt = attempt + 1, wait = wait)
                Result.success()
            }
        }
    }

    companion object {
        fun inputOf(
            profile: ProfileId,
            group: NotificationKey,
            firstAttempt: Int,
        ): Data = workDataOf(PROFILE to profile.value, GROUP to group.value, FIRST_ATTEMPT to firstAttempt)
    }
}
