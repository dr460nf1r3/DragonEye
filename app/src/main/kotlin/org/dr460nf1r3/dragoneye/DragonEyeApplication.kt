package org.dr460nf1r3.dragoneye

import android.app.Application
import androidx.work.Configuration
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.offline.OfflineSchedule
import org.dr460nf1r3.dragoneye.push.AppScope
import org.dr460nf1r3.dragoneye.push.PushStart
import javax.inject.Inject

@HiltAndroidApp
class DragonEyeApplication :
    Application(),
    Configuration.Provider {
    @Inject
    internal lateinit var push: Lazy<PushStart>

    @Inject
    internal lateinit var offline: Lazy<OfflineSchedule>

    @Inject
    @AppScope
    internal lateinit var scope: CoroutineScope

    /** The push, the surfaces and the offline data have one WorkManager. */
    override val workManagerConfiguration: Configuration by lazy { Configuration.Builder().build() }

    /** The first screen does not wait for the push. */
    override fun onCreate() {
        super.onCreate()
        scope.launch { push.get().start() }
        scope.launch { offline.get().follow() }
    }
}
