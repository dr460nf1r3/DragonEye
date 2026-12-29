package org.dr460nf1r3.dragoneye.core.dashboard

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelResults
import org.dr460nf1r3.dragoneye.core.dashboard.kept.DashboardKeeper
import org.dr460nf1r3.dragoneye.core.dashboard.kept.LiveDashboardRefresh
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import java.time.ZoneId

@Module
@InstallIn(SingletonComponent::class)
internal interface DashboardEngineModule {
    @Binds
    fun viewer(viewer: LiveDashboardViewer): DashboardViewer

    @Binds
    fun refresh(refresh: LiveDashboardRefresh): DashboardRefresh

    @Binds
    fun reader(reader: LivePanelReader): PanelReader

    @Binds
    @IntoSet
    fun resultData(results: PanelResults): ProfileData

    @Binds
    @IntoSet
    fun keeper(keeper: DashboardKeeper): DashboardObserver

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
