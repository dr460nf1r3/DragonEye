package org.dr460nf1r3.dragoneye.push.work

import android.content.Context
import androidx.work.WorkManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.alerts.SilenceListener
import org.dr460nf1r3.dragoneye.core.notify.InvestigationQueue
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue

@Module
@InstallIn(SingletonComponent::class)
internal interface WorkModule {
    @Binds
    fun refreshQueue(queue: WorkRefreshQueue): RefreshQueue

    @Binds
    fun investigationQueue(queue: WorkInvestigationQueue): InvestigationQueue

    companion object {
        @Provides
        fun workManager(
            @ApplicationContext context: Context,
        ): WorkManager = WorkManager.getInstance(context)

        @Provides
        fun silenceListener(queue: RefreshQueue): SilenceListener = SilenceListener(queue::refreshSilences)
    }
}
