package org.dr460nf1r3.dragoneye.core.device

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.RecentDashboardStore

/** What the phone keeps about the dashboards of the user. */
@Module
@InstallIn(SingletonComponent::class)
internal object DashboardStoreModule {
    @Provides
    fun choices(files: DeviceFiles): ChoiceStore = files.choices

    @Provides
    fun recentDashboards(files: DeviceFiles): RecentDashboardStore = files.recentDashboards
}
