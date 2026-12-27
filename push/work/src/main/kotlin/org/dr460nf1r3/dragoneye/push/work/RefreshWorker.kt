package org.dr460nf1r3.dragoneye.push.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.PushMessage

/**
 * Makes the notifications of one profile equal to its alerts. The user can delete the profile or turn its notifications
 * off while the work waits, and then it does nothing. WorkManager stores the name of the class, so a new name
 * breaks the work that an older version of the app has left.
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
        val id = inputData.getString(PROFILE)
        val message = inputData.getString(MESSAGE)?.let(PushMessage::parse)
        val profiles = app.profiles().profiles.first()
        val profile = profiles.find { it.id.value == id } ?: return NOTHING_TO_DO
        val state = app.store().state(profile.id).first()
        return if (state.choice == PushChoice.OFF) NOTHING_TO_DO else app.notifier().refresh(profile, message)
    }

    companion object {
        private const val PROFILE = "profile"
        private const val MESSAGE = "message"
        private const val ATTEMPTS = "attempts"
        private val NOTHING_TO_DO = Outcome.Success(Unit)

        fun inputOf(
            profile: ProfileId,
            attempts: Int,
            message: PushMessage? = null,
        ): Data = workDataOf(PROFILE to profile.value, MESSAGE to message?.toJson(), ATTEMPTS to attempts)
    }
}
