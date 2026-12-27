package org.dr460nf1r3.dragoneye.data.prometheus

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.dashboard.LabelQueries

@Module
@InstallIn(SingletonComponent::class)
internal interface PrometheusModule {
    @Binds
    fun bindQueries(queries: ProxyLabelQueries): LabelQueries
}
