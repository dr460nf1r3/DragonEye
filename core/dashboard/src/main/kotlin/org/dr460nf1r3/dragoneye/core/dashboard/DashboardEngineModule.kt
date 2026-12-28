package org.dr460nf1r3.dragoneye.core.dashboard

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import java.time.ZoneId

@Module
@InstallIn(SingletonComponent::class)
internal interface DashboardEngineModule {
    @Binds
    fun viewer(viewer: LiveDashboardViewer): DashboardViewer

    @Binds
    fun reader(reader: LivePanelReader): PanelReader

    @Binds
    fun editor(editor: LiveVariableEditor): VariableEditor

    /** A data source type without an implementation has no options and no filters. */
    @Multibinds
    fun sourceVariables(): Map<String, SourceVariables>

    companion object {
        @Provides
        fun threads(): CalculationThreads = CalculationThreads()

        @Provides
        fun deviceZone(): DeviceZone = DeviceZone(ZoneId::systemDefault)
    }
}
