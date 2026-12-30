package org.dr460nf1r3.dragoneye

import android.app.Application
import androidx.work.Configuration
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.backup.StartRepair
import org.dr460nf1r3.dragoneye.offline.OfflineSchedule
import org.dr460nf1r3.dragoneye.push.AppScope
import org.dr460nf1r3.dragoneye.push.PushStart
import org.dr460nf1r3.dragoneye.update.UpdateSchedule
import javax.inject.Inject

@HiltAndroidApp
class DragonEyeApplication :
    Application(),
    Configuration.Provider {
    @Inject
    internal lateinit var repair: Lazy<StartRepair>

    @Inject
    internal lateinit var push: Lazy<PushStart>

    @Inject
    internal lateinit var offline: Lazy<OfflineSchedule>

    @Inject
    internal lateinit var updates: Lazy<UpdateSchedule>

    @Inject
    @AppScope
    internal lateinit var scope: CoroutineScope

    /** The push, the surfaces, the offline data and the update check have one WorkManager. */
    override val workManagerConfiguration: Configuration by lazy { Configuration.Builder().build() }

    /**
     * The first screen does not wait for the push and the update check. The push waits for the [repair], because it
     * would else work with profiles that go or come again.
     */
    override fun onCreate() {
        super.onCreate()
        scope.launch {
            repair.get().await()
            scope.launch { offline.get().follow() }
            push.get().start()
        }
        scope.launch { updates.get().start(scope) }
    }
}
