package org.dr460nf1r3.dragoneye.core.device

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplateStore
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore

/** The files with what a user saves in the app, which stay after a sign-out. */
@Module
@InstallIn(SingletonComponent::class)
internal object UserWorkModule {
    @Provides
    fun queryLogs(files: DeviceFiles): QueryLogStore = files.queryLogs

    @Provides
    fun templates(files: DeviceFiles): SilenceTemplateStore = files.templates
}
