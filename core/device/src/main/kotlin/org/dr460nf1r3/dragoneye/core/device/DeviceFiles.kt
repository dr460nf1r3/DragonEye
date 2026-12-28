package org.dr460nf1r3.dragoneye.core.device

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedKeptStore
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedStorage
import org.dr460nf1r3.dragoneye.core.device.sealed.KeptFiles
import org.dr460nf1r3.dragoneye.core.device.sealed.KeptFolders
import org.dr460nf1r3.dragoneye.core.device.sealed.KeySetFile
import org.dr460nf1r3.dragoneye.core.device.sealed.MasterKey
import org.dr460nf1r3.dragoneye.core.device.settings.CascadingProfileStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileAppLockSettings
import org.dr460nf1r3.dragoneye.core.device.settings.FileAppearanceSettings
import org.dr460nf1r3.dragoneye.core.device.settings.FileNotificationStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileOfflineStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileProfileStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileQueryLogStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileSurfaceStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileUpdateSettings
import org.dr460nf1r3.dragoneye.core.device.settings.SettingsFiles
import org.dr460nf1r3.dragoneye.core.device.settings.StoredProfileOwners
import org.dr460nf1r3.dragoneye.core.device.settings.applyNightMode
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.ownerOf
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import org.dr460nf1r3.dragoneye.core.update.UpdateSettings
import java.io.File
import java.time.Clock

/**
 * All files of the app. The encrypted ones are in the directory that Android leaves out of a backup, because their
 * master key never leaves the phone. Create one for each app, because a file must not have two stores. What a
 * server gave belongs to the user that [life] gives for a profile, or null without a session.
 */
internal class DeviceFiles(
    context: Context,
    masterKey: MasterKey,
    logger: Logger,
    clock: Clock,
    life: ProfileLife,
    disk: CoroutineDispatcher = Dispatchers.IO,
) {
    private val scope = CoroutineScope(SupervisorJob() + disk)
    private val sealed = context.noBackupFilesDir
    private val key = KeySetFile(File(sealed, "keys"), masterKey, logger)
    private val settings = SettingsFiles(File(context.filesDir, "settings"), scope, logger)

    val sealedStorage: SealedStorage =
        EncryptedStorage(directory = File(sealed, "sealed"), key = key, scope = scope, logger = logger)

    private val savedProfiles = FileProfileStore(settings.profiles())
    val profiles: ProfileStore = CascadingProfileStore(savedProfiles, life.data)
    val owners = StoredProfileOwners(savedProfiles, life.userOf)
    val queryLogs = FileQueryLogStore(settings.queries(), owners, logger)
    private val keptFolders = KeptFolders(File(sealed, "kept"), logger, owners::ownerOf)
    val kept =
        EncryptedKeptStore(
            folders = keptFolders,
            files = KeptFiles(keptFolders, key, logger),
            clock = clock,
            logger = logger,
            disk = disk,
        )

    val offline = FileOfflineStore(settings.offline(), savedProfiles, logger)

    /** Writes for as long as the process lives, because the answer of a closed screen counts too. */
    val keptWriter = KeptWriter(kept, scope) { offline.enabled.first() }
    val notifications = FileNotificationStore(settings.notifications(), savedProfiles, logger)
    val surfaces: SurfaceStore = FileSurfaceStore(settings.surfaces())
    val appLock: AppLockSettings = FileAppLockSettings(settings.appLock())
    val updates: UpdateSettings = FileUpdateSettings(settings.updates(), logger)
    val appearance: AppearanceSettings =
        FileAppearanceSettings(settings.appearance(), logger, context::applyNightMode)

    // Versions before the kept data had this directory.
    init {
        scope.launch { File(sealed, "snapshots").deleteRecursively() }
    }
}
