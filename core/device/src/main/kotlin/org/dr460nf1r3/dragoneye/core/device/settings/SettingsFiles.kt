package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import com.google.crypto.tink.Aead
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.surface.SurfaceState
import org.dr460nf1r3.dragoneye.core.update.UpdateState
import java.io.File

/** The settings that are not secret. Only the journal of a restore is encrypted. */
internal class SettingsFiles(
    private val directory: File,
    scope: CoroutineScope,
    private val logger: Logger,
) {
    private val files = JsonFiles(directory, scope, logger)

    fun profiles(): DataStore<StoredProfiles> =
        files.open(
            name = "profiles.json",
            format = serializer<StoredProfiles>(),
            initial = StoredProfiles(),
            unreadable = StoredProfiles(),
        )

    /** Only a user who used the setting has the file. If it is damaged, the app must not open without a question. */
    fun appLock(): DataStore<StoredAppLock> =
        files.open(
            name = "app-lock.json",
            format = serializer<StoredAppLock>(),
            initial = StoredAppLock(isEnabled = false),
            unreadable = StoredAppLock(isEnabled = true),
        )

    fun appearance(): DataStore<Appearance> =
        files.open(
            name = "appearance.json",
            format = serializer<Appearance>(),
            initial = Appearance(),
            unreadable = Appearance(),
        )

    fun notifications(): DataStore<StoredNotifications> =
        files.open(
            name = "notifications.json",
            format = serializer<StoredNotifications>(),
            initial = StoredNotifications(),
            unreadable = StoredNotifications(),
        )

    /** A user who turned the offline data off has the file. If it is damaged, the phone must not keep data again. */
    fun offline(): DataStore<StoredOffline> =
        files.open(
            name = "offline.json",
            format = serializer<StoredOffline>(),
            initial = StoredOffline(),
            unreadable = StoredOffline(isOn = false),
        )

    fun pendingEnds(): DataStore<StoredPendingEnds> =
        files.open(
            name = "pending-ends.json",
            format = serializer<StoredPendingEnds>(),
            initial = StoredPendingEnds(),
            unreadable = StoredPendingEnds(),
        )

    fun surfaces(): DataStore<SurfaceState> =
        files.open(
            name = "surfaces.json",
            format = serializer<SurfaceState>(),
            initial = SurfaceState(),
            unreadable = SurfaceState(),
        )

    fun logs(): DataStore<LogSettings> =
        files.open(
            name = "logs.json",
            format = serializer<LogSettings>(),
            initial = LogSettings(),
            unreadable = LogSettings(),
        )

    fun alertList(): DataStore<StoredAlertList> =
        files.open(
            name = "alert-list.json",
            format = serializer<StoredAlertList>(),
            initial = StoredAlertList(),
            unreadable = StoredAlertList(),
        )

    fun updates(): DataStore<UpdateState> =
        files.open(
            name = "updates.json",
            format = serializer<UpdateState>(),
            initial = UpdateState(),
            unreadable = UpdateState(),
        )

    /** No DataStore, because the deletion must also succeed without free storage. */
    fun restoreJournal(key: Aead): FileJournal =
        FileJournal(file = File(directory, "restore-journal.json"), key = key, logger = logger)
}
