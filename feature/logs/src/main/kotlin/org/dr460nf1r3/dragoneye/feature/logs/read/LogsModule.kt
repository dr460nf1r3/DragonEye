package org.dr460nf1r3.dragoneye.feature.logs.read

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.run.LogRuns

@Module
@InstallIn(ViewModelComponent::class)
internal object LogsModule {
    /** Not shared, because each log screen has a run of its own. */
    @Provides
    fun runs(source: LogSource): LogRuns = LogRuns(source)
}
