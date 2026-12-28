package org.dr460nf1r3.dragoneye.core.dashboard

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId

@Module
@InstallIn(SingletonComponent::class)
internal interface DashboardEngineModule {
    @Binds
    fun viewer(viewer: LiveDashboardViewer): DashboardViewer

    @Binds
    fun reader(reader: LivePanelReader): PanelReader

    companion object {
        @Provides
        fun threads(): CalculationThreads = CalculationThreads()

        @Provides
        fun deviceZone(): DeviceZone = DeviceZone(ZoneId::systemDefault)
    }
}
