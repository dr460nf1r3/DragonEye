package org.dr460nf1r3.dragoneye.core.device

import android.content.Context
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.auth.StorageKey
import org.dr460nf1r3.dragoneye.core.backup.JournalFile
import org.dr460nf1r3.dragoneye.core.backup.ProfileListStore
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedChoiceStore
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedKeptStore
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedRecentStore
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedStorage
import org.dr460nf1r3.dragoneye.core.device.sealed.KeptFiles
import org.dr460nf1r3.dragoneye.core.device.sealed.KeptFolders
import org.dr460nf1r3.dragoneye.core.device.sealed.KeySetFile
import org.dr460nf1r3.dragoneye.core.device.sealed.KeySetStorageKey
import org.dr460nf1r3.dragoneye.core.device.sealed.MasterKey
import org.dr460nf1r3.dragoneye.core.device.sealed.OwnedFolders
import org.dr460nf1r3.dragoneye.core.device.settings.CascadingProfileStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileAlertListSettings
import org.dr460nf1r3.dragoneye.core.device.settings.FileAppLockSettings
import org.dr460nf1r3.dragoneye.core.device.settings.FileAppearanceSettings
import org.dr460nf1r3.dragoneye.core.device.settings.FileAssistantSettings
import org.dr460nf1r3.dragoneye.core.device.settings.FileChatStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileInvestigationStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileLogSettingsStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileNotificationStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileOfflineStore
import org.dr460nf1r3.dragoneye.core.device.settings.FilePendingEnds
import org.dr460nf1r3.dragoneye.core.device.settings.FileProfileStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileQueryLogStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileSilenceTemplateStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileSurfaceStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileUpdateSettings
import org.dr460nf1r3.dragoneye.core.device.settings.SavedProfileList
import org.dr460nf1r3.dragoneye.core.device.settings.SettingsFiles
import org.dr460nf1r3.dragoneye.core.device.settings.StoredProfileOwners
import org.dr460nf1r3.dragoneye.core.device.settings.applyNightMode
import org.dr460nf1r3.dragoneye.core.device.settings.hasEndOf
import org.dr460nf1r3.dragoneye.core.device.share.CachedShares
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.logs.LogSettingsStore
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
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
    private val plain = File(context.filesDir, "settings")
    private val settings = SettingsFiles(plain, scope, logger)
    private val encrypted =
        EncryptedStorage(
            directory = File(sealed, "sealed"),
            key = key,
            scope = scope,
            logger = logger,
            plainFiles = mapOf("queries" to File(plain, "queries.json")),
        )

    val sealedStorage: SealedStorage = encrypted
    val storageKey: StorageKey = KeySetStorageKey(key, logger, disk)

    val savedProfiles = FileProfileStore(settings.profiles(), logger)
    val pendingEnds = FilePendingEnds(settings.pendingEnds(), logger)
    val profiles: ProfileStore = CascadingProfileStore(savedProfiles, life.data, pendingEnds.ends)
    val owners = StoredProfileOwners(savedProfiles, life.userOf)
    private val fileOwners = StoredProfileOwners(savedProfiles, life.userOf, pendingEnds.ends)
    val queryLogs = FileQueryLogStore(encrypted, logger, fileOwners)
    val templates = FileSilenceTemplateStore(encrypted, logger, fileOwners)
    val choices = EncryptedChoiceStore(encrypted, logger, fileOwners)
    val recentDashboards = EncryptedRecentStore(encrypted, logger, fileOwners)
    val offline =
        FileOfflineStore(
            file = settings.offline(),
            owners = fileOwners,
            profiles = savedProfiles,
            pending = pendingEnds.ends,
            logger = logger,
        )

    // Without data for offline use, no entry has an owner, so nothing is read or written.
    private val keptFolders =
        KeptFolders(File(sealed, "kept"), logger) { profile ->
            if (offline.enabled.first()) fileOwners.ownerOf(profile) else null
        }
    val kept =
        EncryptedKeptStore(
            folders = keptFolders,
            files = KeptFiles(keptFolders, key, logger),
            clock = clock,
            logger = logger,
            disk = disk,
        )

    /** Writes for as long as the process lives, because the answer of a closed screen counts too. */
    val keptWriter = KeptWriter(kept, scope)
    val notifications =
        FileNotificationStore(
            file = settings.notifications(),
            profiles = savedProfiles,
            pending = pendingEnds.ends,
            logger = logger,
        )
    val assistant =
        FileAssistantSettings(
            storage = encrypted,
            profiles = savedProfiles,
            pending = pendingEnds.ends,
            logger = logger,
        )

    // For the data that goes at each end, also at the one of a session.
    private val sessionOwners =
        StoredProfileOwners(
            profiles = savedProfiles,
            userOf = life.userOf,
            pending = pendingEnds.ends,
            isHidden = Set<PendingEnd>::hasEndOf,
        )
    val investigations = FileInvestigationStore(encrypted, logger, sessionOwners)
    val chats =
        FileChatStore(
            folders = OwnedFolders(File(sealed, "chats"), logger),
            key = key,
            owners = sessionOwners,
            clock = clock,
            logger = logger,
            disk = disk,
        )
    val surfaces: SurfaceStore = FileSurfaceStore(settings.surfaces(), pendingEnds.ends)
    val shares =
        CachedShares(
            place =
                CachedShares.Place(File(context.cacheDir, "shared")) { file ->
                    FileProvider.getUriForFile(context, "${context.packageName}.shared", file).toString()
                },
            owners = fileOwners,
            clock = clock,
            logger = logger,
            scope = scope,
            disk = disk,
        )
    val appLock = FileAppLockSettings(settings.appLock(), logger)
    val logSettings: LogSettingsStore = FileLogSettingsStore(settings.logs(), logger)
    val alertList = FileAlertListSettings(settings.alertList(), logger)
    val updates: UpdateSettings = FileUpdateSettings(settings.updates(), logger)
    val appearance = FileAppearanceSettings(settings.appearance(), logger, context::applyNightMode)
    val profileList: ProfileListStore = SavedProfileList(shown = profiles, saved = savedProfiles, logger = logger)
    val restoreJournal: JournalFile = settings.restoreJournal(key)

    init {
        scope.launch { deleteUnwanted() }
        scope.launch { shares.deleteOld() }
        scope.launch {
            encrypted.movePlainFiles()
            if (encrypted.has("queries")) queryLogs.adoptOldLogs()
        }
    }

    // Versions before the kept data had the directory. The process can end between the choice of the user and the
    // deletion of the kept data.
    private suspend fun deleteUnwanted() {
        File(sealed, "snapshots").deleteRecursively()
        if (!offline.enabled.first()) keptWriter.clear()
    }
}
