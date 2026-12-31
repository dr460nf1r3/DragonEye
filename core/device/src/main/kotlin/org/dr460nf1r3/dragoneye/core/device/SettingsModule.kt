package org.dr460nf1r3.dragoneye.core.device

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.logs.LogSettingsStore
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.update.UpdateSettings

/** The settings of the app, each one as the contract of the module that needs it. */
@Module
@InstallIn(SingletonComponent::class)
internal object SettingsModule {
    @Provides
    fun appLock(files: DeviceFiles): AppLockSettings = files.appLock

    @Provides
    fun assistant(files: DeviceFiles): AssistantSettings = files.assistant

    @Provides
    fun appearance(files: DeviceFiles): AppearanceSettings = files.appearance

    @Provides
    fun logSettings(files: DeviceFiles): LogSettingsStore = files.logSettings

    @Provides
    fun updates(files: DeviceFiles): UpdateSettings = files.updates
}
