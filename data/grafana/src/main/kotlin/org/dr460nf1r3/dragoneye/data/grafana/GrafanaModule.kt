package org.dr460nf1r3.dragoneye.data.grafana

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import org.dr460nf1r3.dragoneye.core.dashboard.AccountSource
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardObserver
import org.dr460nf1r3.dragoneye.core.dashboard.GrafanaFiles
import org.dr460nf1r3.dragoneye.core.dashboard.ObservedDashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.PanelQueries

@Module
@InstallIn(SingletonComponent::class)
internal interface GrafanaModule {
    /** Another module adds an observer with `@IntoSet`. */
    @Multibinds
    fun observers(): Set<DashboardObserver>

    @Binds
    fun bindQueries(queries: GrafanaPanelQueries): PanelQueries

    @Binds
    fun bindAccounts(accounts: GrafanaAccountSource): AccountSource

    @Binds
    fun bindFiles(files: PublicFiles): GrafanaFiles

    companion object {
        @Provides
        fun provideCatalog(
            catalog: GrafanaDashboardCatalog,
            observers: Set<@JvmSuppressWildcards DashboardObserver>,
        ): DashboardCatalog = ObservedDashboardCatalog(catalog, observers)
    }
}
