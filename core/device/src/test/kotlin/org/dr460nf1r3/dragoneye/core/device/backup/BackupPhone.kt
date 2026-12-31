package org.dr460nf1r3.dragoneye.core.device.backup

import android.content.Context
import android.content.ContextWrapper
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import okhttp3.OkHttpClient
import org.dr460nf1r3.dragoneye.core.auth.Authentication
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.TransportTrust
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.auth.loginNames
import org.dr460nf1r3.dragoneye.core.backup.AppBackups
import org.dr460nf1r3.dragoneye.core.backup.BackedPhone
import org.dr460nf1r3.dragoneye.core.backup.BackupParts
import org.dr460nf1r3.dragoneye.core.backup.BackupStamp
import org.dr460nf1r3.dragoneye.core.backup.RelayMembership
import org.dr460nf1r3.dragoneye.core.device.DeviceFiles
import org.dr460nf1r3.dragoneye.core.device.ProfileLife
import org.dr460nf1r3.dragoneye.core.device.sealed.MemoryMasterKey
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileData
import org.dr460nf1r3.dragoneye.testing.fakes.MovedClock
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

private val LOGINS = JsonDataSerializer(JsonObject.serializer(), JsonObject(emptyMap()))

/** One process of a phone with the real files in its own [directory] and with its own [masterKey]. */
internal class BackupPhone(
    context: Context,
    val directory: File,
    masterKey: MemoryMasterKey = MemoryMasterKey(),
) {
    val logger = FakeLogger()

    /** Runs while the phone leaves the relays, so the new data is there and the list has the old profiles. */
    var onLeave: () -> Unit = {}

    /** Runs before the deletion of the old data, so the list has the new profiles. */
    var onForget: () -> Unit = {}

    private val sessions = AtomicReference<Sessions>()
    private val place =
        object : ContextWrapper(context) {
            override fun getFilesDir(): File = File(directory, "files")

            override fun getNoBackupFilesDir(): File = File(directory, "no_backup")
        }
    val files: DeviceFiles =
        DeviceFiles(
            context = place,
            masterKey = masterKey,
            logger = logger,
            clock = MovedClock(),
            life = ProfileLife(userOf = { sessions.get().loginNames(it) }, data = profileDataOf { emptySet() }),
        )
    private val pending by lazy { files.pendingEnds }
    private val data by lazy {
        val first = FakeProfileData { onForget() }
        profileDataOf(pending) {
            with(files) {
                setOf(first, savedProfiles, queryLogs, templates, choices, notifications, offline, assistant)
            }
        }
    }

    val authentication: Authentication =
        Authentication(
            transport =
                Transport(
                    client = OkHttpClient(),
                    trust = NoTrust,
                    localNetwork = FakeLocalNetworkAccess(),
                    network = FakeDeviceNetwork(),
                ),
            storage = files.sealedStorage,
            endedLogins = pending,
            clock = MovedClock(),
            logger = logger,
        ).also { sessions.set(it.sessions) }

    /** The same parts as in the sets of the app. */
    val backups: AppBackups by lazy {
        val settings =
            with(SettingPartModule) {
                setOf(appearance(files, logger), appLock(files, logger), logs(files, logger)) +
                    setOf(offline(files, logger), notificationRules(files, logger), updates(files, logger)) +
                    setOf(alertList(files, logger), connections(files))
            }
        val stores =
            with(ProfilePartModule) {
                setOf(queries(files), templates(files), choices(files), notifications(files), offline(files)) +
                    assistant(files)
            }
        AppBackups(
            parts = BackupParts(settings, stores + authentication.backupParts),
            phone =
                BackedPhone(
                    profiles = files.profileList,
                    journal = files.restoreJournal,
                    relays = Relays(),
                    data = data,
                    pending = pending,
                ),
            stamp = BackupStamp("0.3.0", MovedClock()) { "${UUID.randomUUID()}" },
            logger = logger,
        )
    }

    /** The logins as the file has them, without the way over a server. */
    suspend fun saveLogins(text: String) {
        val logins = Json.decodeFromString(JsonObject.serializer(), text)
        files.sealedStorage.open("sessions", LOGINS).updateData { logins }
    }

    suspend fun logins(): String =
        files.sealedStorage
            .open("sessions", LOGINS)
            .data
            .first()
            .toString()

    private object NoTrust : TransportTrust {
        override fun trustManager(includesUserStore: Boolean) = error("No request")
    }

    private inner class Relays : RelayMembership {
        override suspend fun leave(profiles: List<Profile>) = onLeave()

        override fun renew() = Unit
    }
}
