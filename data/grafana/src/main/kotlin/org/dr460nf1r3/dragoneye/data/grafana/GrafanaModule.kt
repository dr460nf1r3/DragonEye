package org.dr460nf1r3.dragoneye.data.grafana

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.PanelQueries

@Module
@InstallIn(SingletonComponent::class)
internal interface GrafanaModule {
    @Binds
    fun bindCatalog(catalog: GrafanaDashboardCatalog): DashboardCatalog

    @Binds
    fun bindQueries(queries: GrafanaPanelQueries): PanelQueries

    companion object {
        @Provides
        fun provideParserThreads(): ParserThreads = ParserThreads()
    }
}
