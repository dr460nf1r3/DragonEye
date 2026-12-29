package org.dr460nf1r3.dragoneye.data.prometheus

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.AlertListing
import org.dr460nf1r3.dragoneye.core.dashboard.AlertStateSource
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardViewer
import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealthSource
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.query.PromqlCatalog
import org.dr460nf1r3.dragoneye.core.query.completion.PromqlCompletion
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.core.query.rule.RuleAlertListing
import org.dr460nf1r3.dragoneye.core.query.rule.RuleSource
import org.dr460nf1r3.dragoneye.core.query.target.TargetSource

@Module
@InstallIn(SingletonComponent::class)
internal interface PrometheusModule {
    @Binds
    @IntoMap
    @StringKey("prometheus")
    fun variables(variables: PrometheusVariables): SourceVariables

    @Binds
    fun bindAlertStates(states: ProxyAlertStates): AlertStateSource

    @Binds
    @IntoSet
    fun bindAlertStatesData(states: ProxyAlertStates): ProfileData

    companion object {
        @Provides
        fun catalog(
            http: AuthenticatedHttp,
            threads: ParserThreads,
        ): PromqlCatalog = ProxyPromqlCatalog(http, threads)

        @Provides
        fun completion(
            catalog: PromqlCatalog,
            owners: ProfileOwners,
        ): PromqlCompletion = PromqlCompletion(catalog, owners)

        @Provides
        fun console(viewer: DashboardViewer): Console = Console(viewer)

        @Provides
        fun targets(
            http: AuthenticatedHttp,
            threads: ParserThreads,
        ): TargetSource = ProxyTargetSource(http, threads)

        @Provides
        fun rules(
            http: AuthenticatedHttp,
            threads: ParserThreads,
        ): RuleSource = ProxyRuleSource(http, threads)

        @Provides
        fun alertListing(rules: RuleSource): AlertListing = RuleAlertListing(rules)

        @Provides
        fun health(
            http: AuthenticatedHttp,
            threads: ParserThreads,
        ): PrometheusHealthSource = ProxyPrometheusHealth(http, threads)
    }
}
