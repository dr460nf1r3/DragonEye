package org.dr460nf1r3.dragoneye.feature.logs.read

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.run.LiveRuns
import org.dr460nf1r3.dragoneye.core.logs.run.LogRuns
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingRuns
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import java.time.Clock

@Module
@InstallIn(ViewModelComponent::class)
internal object LogsModule {
    /** Each log screen has a run of its own. */
    @Provides
    @ViewModelScoped
    fun runs(source: LogSource): LogRuns = LogRuns(source)

    @Provides
    @ViewModelScoped
    fun live(
        source: LogSource,
        runs: LogRuns,
        network: DeviceNetwork,
        clock: Clock,
    ): LiveRuns = LiveRuns(source = source, runs = runs, network = network, clock = clock)

    @Provides
    @ViewModelScoped
    fun surrounding(
        source: LogSource,
        clock: Clock,
    ): SurroundingRuns = SurroundingRuns(source, clock)
}
