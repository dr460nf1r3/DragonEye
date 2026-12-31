package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.google.crypto.tink.Aead
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.surface.SurfaceState
import org.dr460nf1r3.dragoneye.core.update.UpdateState
import java.io.File

/** The settings that are not secret. Only the journal of a restore is encrypted. */
internal class SettingsFiles(
    private val directory: File,
    private val scope: CoroutineScope,
    private val logger: Logger,
) {
    fun profiles(): DataStore<StoredProfiles> =
        open(
            name = "profiles.json",
            format = serializer<StoredProfiles>(),
            initial = StoredProfiles(),
            unreadable = StoredProfiles(),
        )

    /** Only a user who used the setting has the file. If it is damaged, the app must not open without a question. */
    fun appLock(): DataStore<StoredAppLock> =
        open(
            name = "app-lock.json",
            format = serializer<StoredAppLock>(),
            initial = StoredAppLock(isEnabled = false),
            unreadable = StoredAppLock(isEnabled = true),
        )

    fun appearance(): DataStore<Appearance> =
        open(
            name = "appearance.json",
            format = serializer<Appearance>(),
            initial = Appearance(),
            unreadable = Appearance(),
        )

    fun notifications(): DataStore<StoredNotifications> =
        open(
            name = "notifications.json",
            format = serializer<StoredNotifications>(),
            initial = StoredNotifications(),
            unreadable = StoredNotifications(),
        )

    /** A user who turned the offline data off has the file. If it is damaged, the phone must not keep data again. */
    fun offline(): DataStore<StoredOffline> =
        open(
            name = "offline.json",
            format = serializer<StoredOffline>(),
            initial = StoredOffline(),
            unreadable = StoredOffline(isOn = false),
        )

    fun pendingEnds(): DataStore<StoredPendingEnds> =
        open(
            name = "pending-ends.json",
            format = serializer<StoredPendingEnds>(),
            initial = StoredPendingEnds(),
            unreadable = StoredPendingEnds(),
        )

    fun surfaces(): DataStore<SurfaceState> =
        open(
            name = "surfaces.json",
            format = serializer<SurfaceState>(),
            initial = SurfaceState(),
            unreadable = SurfaceState(),
        )

    fun logs(): DataStore<LogSettings> =
        open(
            name = "logs.json",
            format = serializer<LogSettings>(),
            initial = LogSettings(),
            unreadable = LogSettings(),
        )

    fun updates(): DataStore<UpdateState> =
        open(
            name = "updates.json",
            format = serializer<UpdateState>(),
            initial = UpdateState(),
            unreadable = UpdateState(),
        )

    /** No DataStore, because the deletion must also succeed without free storage. */
    fun restoreJournal(key: Aead): FileJournal =
        FileJournal(file = File(directory, "restore-journal.json"), key = key, logger = logger)

    private fun <T> open(
        name: String,
        format: KSerializer<T>,
        initial: T,
        unreadable: T,
    ): DataStore<T> =
        DataStoreFactory.create(
            serializer = JsonDataSerializer(format, initial),
            corruptionHandler =
                ReplaceFileCorruptionHandler { exception ->
                    logger.warn("The settings file $name cannot be read", exception)
                    unreadable
                },
            scope = scope,
            produceFile = { File(directory, name) },
        )
}
