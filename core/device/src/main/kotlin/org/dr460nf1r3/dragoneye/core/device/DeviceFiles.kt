package org.dr460nf1r3.dragoneye.core.device

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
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
import org.dr460nf1r3.dragoneye.core.device.settings.ProfileOwners
import org.dr460nf1r3.dragoneye.core.device.settings.SettingsFiles
import org.dr460nf1r3.dragoneye.core.device.settings.applyNightMode
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import java.io.File

/**
 * All files of the app. The encrypted ones are in the directory that Android leaves out of a backup, because their
 * master key never leaves the phone. Create one for each app, because a file must not have two stores. What a
 * server gave belongs to the user that [userOf] gives for a profile, or null without a session.
 */
internal class DeviceFiles(
    context: Context,
    masterKey: MasterKey,
    logger: Logger,
    userOf: (ProfileId) -> Flow<String?>,
    data: AllProfileData,
    disk: CoroutineDispatcher = Dispatchers.IO,
) {
    private val scope = CoroutineScope(SupervisorJob() + disk)
    private val sealed = context.noBackupFilesDir
    private val key = KeySetFile(File(sealed, "keys"), masterKey, logger)
    private val settings = SettingsFiles(File(context.filesDir, "settings"), scope, logger)

    val sealedStorage: SealedStorage =
        EncryptedStorage(directory = File(sealed, "sealed"), key = key, scope = scope, logger = logger)
    val snapshots =
        EncryptedSnapshotStore(
            folders = SnapshotFolders(File(sealed, "snapshots"), logger) { userOf(it).first() },
            key = key,
            logger = logger,
            disk = disk,
        )
    private val savedProfiles = FileProfileStore(settings.profiles())
    val profiles: ProfileStore = CascadingProfileStore(savedProfiles, data)
    val queryLogs = FileQueryLogStore(settings.queries(), ProfileOwners(savedProfiles, userOf), logger)
    val notifications = FileNotificationStore(settings.notifications(), logger)
    val surfaces: SurfaceStore = FileSurfaceStore(settings.surfaces())
    val appLock: AppLockSettings = FileAppLockSettings(settings.appLock())
    val appearance: AppearanceSettings =
        FileAppearanceSettings(settings.appearance(), logger, context::applyNightMode)
}
