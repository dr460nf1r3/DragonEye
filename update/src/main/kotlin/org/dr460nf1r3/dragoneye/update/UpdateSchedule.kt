package org.dr460nf1r3.dragoneye.update

import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.update.InstalledApp
import org.dr460nf1r3.dragoneye.core.update.UpdateDisplay
import org.dr460nf1r3.dragoneye.core.update.UpdateSettings
import org.dr460nf1r3.dragoneye.core.update.noticeFor
import org.dr460nf1r3.dragoneye.core.update.startWith
import java.time.Duration
import javax.inject.Inject

private const val CHECK = "update-check"

/**
 * Checks each day while the user permits it, and removes what an update or the switch made old. The policy `UPDATE`
 * keeps the time of the last run, so a start of the app does not begin the day again.
 */
class UpdateSchedule
    @Inject
    internal constructor(
        private val workManager: WorkManager,
        private val settings: UpdateSettings,
        private val display: UpdateDisplay,
        private val installed: InstalledApp,
    ) {
        /** Call it one time at the start of the process. It follows the switch until the [scope] ends. */
        fun start(scope: CoroutineScope) {
            scope.launch {
                settings.update { it.startWith(installed.version) }
                settings.state
                    .map { it.isOn }
                    .distinctUntilChanged()
                    .collect { isOn -> if (isOn) begin() else end() }
            }
            scope.launch {
                settings.state
                    .map { it.noticeFor(installed.version) != null }
                    .distinctUntilChanged()
                    .collect { hasNotice -> if (!hasNotice) display.withdraw() }
            }
        }

        private suspend fun begin() {
            display.open()
            val request =
                PeriodicWorkRequestBuilder<UpdateWorker>(Duration.ofDays(1))
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
            workManager.enqueueUniquePeriodicWork(CHECK, ExistingPeriodicWorkPolicy.UPDATE, request).await()
        }

        private suspend fun end() {
            workManager.cancelUniqueWork(CHECK).await()
            display.close()
        }
    }
