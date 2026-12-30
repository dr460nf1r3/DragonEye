package org.dr460nf1r3.dragoneye.data.loki

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.StringKey
import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.query.completion.LogqlCompletion

@Module
@InstallIn(SingletonComponent::class)
internal interface LokiModule {
    @Binds
    fun bindLogs(logs: ProxyLogSource): LogSource

    @Binds
    @IntoMap
    @StringKey("loki")
    fun variables(variables: LokiVariables): SourceVariables

    companion object {
        @Provides
        fun completion(logs: LogSource): LogqlCompletion = LogqlCompletion(logs)
    }
}
