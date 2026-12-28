package org.dr460nf1r3.dragoneye.core.device

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedChoiceStore
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedSnapshotStore
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedStorage
import org.dr460nf1r3.dragoneye.core.device.sealed.KeySetFile
import org.dr460nf1r3.dragoneye.core.device.sealed.MasterKey
import org.dr460nf1r3.dragoneye.core.device.sealed.SnapshotFolders
import org.dr460nf1r3.dragoneye.core.device.settings.CascadingProfileStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileAppLockSettings
import org.dr460nf1r3.dragoneye.core.device.settings.FileAppearanceSettings
import org.dr460nf1r3.dragoneye.core.device.settings.FileNotificationStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileProfileStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileQueryLogStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileSurfaceStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileUpdateSettings
import org.dr460nf1r3.dragoneye.core.device.settings.SettingsFiles
import org.dr460nf1r3.dragoneye.core.device.settings.applyNightMode
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import org.dr460nf1r3.dragoneye.core.update.UpdateSettings
import java.io.File

/**
 * All files of the app. The encrypted ones are in the directory that Android leaves out of a backup, because their
 * master key never leaves the phone. Create one for each app, because a file must not have two stores. The snapshots
 * and the choices belong to the user that [userOf] gives for a profile, or null without a session. [forgetAlerts]
 * removes the notifications of a profile together with their state.
 */
internal class DeviceFiles(
    context: Context,
    masterKey: MasterKey,
    logger: Logger,
    userOf: suspend (ProfileId) -> String?,
    forgetAlerts: suspend (ProfileId) -> Unit,
    disk: CoroutineDispatcher = Dispatchers.IO,
) {
    private val scope = CoroutineScope(SupervisorJob() + disk)
    private val sealed = context.noBackupFilesDir
    private val key = KeySetFile(File(sealed, "keys"), masterKey, logger)
    private val settings = SettingsFiles(File(context.filesDir, "settings"), scope, logger)

    val sealedStorage: SealedStorage =
        EncryptedStorage(directory = File(sealed, "sealed"), key = key, scope = scope, logger = logger)
    val snapshots: SnapshotStore =
        EncryptedSnapshotStore(
            folders = SnapshotFolders(File(sealed, "snapshots"), logger, userOf),
            key = key,
            logger = logger,
            disk = disk,
        )
    val choices: ChoiceStore = EncryptedChoiceStore(sealedStorage, logger, userOf)
    private val queries = FileQueryLogStore(settings.queries(), logger)
    val queryLogs: QueryLogStore = queries
    private val storedProfiles = FileProfileStore(settings.profiles())
    private val states = FileNotificationStore(settings.notifications(), storedProfiles, logger)
    val notifications: NotificationStore = states
    private val shown = FileSurfaceStore(settings.surfaces())
    val surfaces: SurfaceStore = shown
    val profiles: ProfileStore =
        CascadingProfileStore(
            storedProfiles,
            forgetGrafana = { profile ->
                snapshots.deleteAll(profile)
                choices.deleteAll(profile)
                shown.delete(profile)
                forgetAlerts(profile)
            },
            queries::delete,
            states::delete,
        )
    val appLock: AppLockSettings = FileAppLockSettings(settings.appLock())
    val updates: UpdateSettings = FileUpdateSettings(settings.updates(), logger)
    val appearance: AppearanceSettings =
        FileAppearanceSettings(settings.appearance(), logger, context::applyNightMode)
}
