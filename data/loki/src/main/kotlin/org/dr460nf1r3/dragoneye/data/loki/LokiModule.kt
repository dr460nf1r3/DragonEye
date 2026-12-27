package org.dr460nf1r3.dragoneye.data.loki

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.logs.LogSource

@Module
@InstallIn(SingletonComponent::class)
internal interface LokiModule {
    @Binds
    fun bindLogs(logs: ProxyLogSource): LogSource
}
