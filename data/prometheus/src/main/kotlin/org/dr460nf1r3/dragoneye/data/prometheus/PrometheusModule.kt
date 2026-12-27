package org.dr460nf1r3.dragoneye.data.prometheus

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardViewer
import org.dr460nf1r3.dragoneye.core.dashboard.LabelQueries
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealthSource
import org.dr460nf1r3.dragoneye.core.query.PromqlCatalog
import org.dr460nf1r3.dragoneye.core.query.completion.PromqlCompletion
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.core.query.rule.RuleSource
import org.dr460nf1r3.dragoneye.core.query.target.TargetSource

@Module
@InstallIn(SingletonComponent::class)
internal interface PrometheusModule {
    @Binds
    fun bindQueries(queries: ProxyLabelQueries): LabelQueries

    companion object {
        @Provides
        fun catalog(http: AuthenticatedHttp): PromqlCatalog = ProxyPromqlCatalog(http)

        @Provides
        fun completion(catalog: PromqlCatalog): PromqlCompletion = PromqlCompletion(catalog)

        @Provides
        fun console(viewer: DashboardViewer): Console = Console(viewer)

        @Provides
        fun targets(http: AuthenticatedHttp): TargetSource = ProxyTargetSource(http)

        @Provides
        fun rules(http: AuthenticatedHttp): RuleSource = ProxyRuleSource(http)

        @Provides
        fun health(http: AuthenticatedHttp): PrometheusHealthSource = ProxyPrometheusHealth(http)
    }
}
