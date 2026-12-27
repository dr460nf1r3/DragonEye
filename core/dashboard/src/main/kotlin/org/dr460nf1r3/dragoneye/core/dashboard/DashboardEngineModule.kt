package org.dr460nf1r3.dragoneye.core.dashboard

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface DashboardEngineModule {
    @Binds
    fun viewer(viewer: LiveDashboardViewer): DashboardViewer

    companion object {
        @Provides
        fun threads(): CalculationThreads = CalculationThreads()
    }
}
