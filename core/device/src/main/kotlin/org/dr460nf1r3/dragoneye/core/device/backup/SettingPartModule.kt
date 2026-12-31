package org.dr460nf1r3.dragoneye.core.device.backup

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.backup.SettingPart
import org.dr460nf1r3.dragoneye.core.device.DeviceFiles
import org.dr460nf1r3.dragoneye.core.device.settings.StoredAlertList
import org.dr460nf1r3.dragoneye.core.device.settings.StoredAppLock
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.SilenceRule

/** The settings of the phone in a backup. An architecture test finds a file that is missing here. */
@Module
@InstallIn(SingletonComponent::class)
internal object SettingPartModule {
    @Provides
    @IntoSet
    fun appearance(
        files: DeviceFiles,
        logger: Logger,
    ): SettingPart<*> =
        SavedSetting(
            name = "appearance",
            format = Appearance.serializer(),
            saved = files.appearance.appearance,
            save = files.appearance::replace,
            logger = logger,
        )

    @Provides
    @IntoSet
    fun alertList(
        files: DeviceFiles,
        logger: Logger,
    ): SettingPart<*> =
        SavedSetting(
            name = "alert-list",
            format = StoredAlertList.serializer(),
            saved = files.alertList.hasAllProfiles.map(::StoredAlertList),
            save = { files.alertList.setAllProfiles(it.hasAllProfiles) },
            logger = logger,
        )

    @Provides
    @IntoSet
    fun appLock(
        files: DeviceFiles,
        logger: Logger,
    ): SettingPart<*> =
        SavedSetting(
            name = "app-lock",
            format = StoredAppLock.serializer(),
            saved = files.appLock.enabled.map(::StoredAppLock),
            save = { files.appLock.replace(it.isEnabled) },
            logger = logger,
        )

    @Provides
    @IntoSet
    fun logs(
        files: DeviceFiles,
        logger: Logger,
    ): SettingPart<*> =
        SavedSetting(
            name = "logs",
            format = LogSettings.serializer(),
            saved = files.logSettings.settings,
            save = { settings -> files.logSettings.update { settings } },
            logger = logger,
            accepts = { it.limit in LogQuery.LIMITS },
        )

    /** Turning it off deletes nothing here, because the snapshots go with the old profiles. */
    @Provides
    @IntoSet
    fun offline(
        files: DeviceFiles,
        logger: Logger,
    ): SettingPart<*> =
        SavedSetting(
            name = "offline",
            format = OfflineSwitch.serializer(),
            saved = files.offline.enabled.map(::OfflineSwitch),
            save = { files.offline.setEnabled(it.isOn) },
            logger = logger,
        )

    @Provides
    @IntoSet
    fun notificationRules(
        files: DeviceFiles,
        logger: Logger,
    ): SettingPart<*> =
        SavedSetting(
            name = "notifications",
            format = NotificationRules.serializer(),
            saved = files.notifications.rules,
            save = { rules -> files.notifications.updateRules { rules } },
            logger = logger,
            accepts = { it.silences.leadMinutes in SilenceRule.LEADS },
        )

    @Provides
    @IntoSet
    fun updates(
        files: DeviceFiles,
        logger: Logger,
    ): SettingPart<*> =
        SavedSetting(
            name = "updates",
            format = UpdateAnswer.serializer(),
            saved = files.updates.state.map { UpdateAnswer(it.choice) },
            save = { answer -> files.updates.update { it.copy(choice = answer.choice) } },
            logger = logger,
        )

    @Provides
    @IntoSet
    fun connections(files: DeviceFiles): SettingPart<*> = ConnectionPart(files.assistant)
}
