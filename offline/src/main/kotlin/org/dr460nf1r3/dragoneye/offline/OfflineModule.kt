package org.dr460nf1r3.dragoneye.offline

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardObserver

@Module
@InstallIn(SingletonComponent::class)
internal interface OfflineModule {
    @Binds
    @IntoSet
    fun starWatch(watch: StarWatch): DashboardObserver
}
