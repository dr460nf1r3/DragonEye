package org.dr460nf1r3.dragoneye.core.device.backup

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.backup.Backup
import org.dr460nf1r3.dragoneye.core.backup.OpenedBackup
import org.dr460nf1r3.dragoneye.core.device.sealed.MemoryMasterKey
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

private const val PASSWORD = "correct horse" // trufflehog:ignore
private val DONE = Outcome.Success(Unit)
private val FULL = Outcome.Failure(StackError.StorageFailed)
private val SECRETS = listOf("bearer-secret", "refresh-secret", "fire-secret", "account-secret", "relay-secret")

/** The files of two phones, each one with its own key. */
@RunWith(RobolectricTestRunner::class)
class RealBackupTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun phone(
        name: String,
        masterKey: MemoryMasterKey = MemoryMasterKey(),
    ) = BackupPhone(RuntimeEnvironment.getApplication(), File(folder.root, name), masterKey)

    private suspend fun BackupPhone.readable(): String =
        backups
            .create(password = null)
            .expectSuccess()
            .decodeToString()

    private suspend fun BackupPhone.opened(file: ByteArray): Backup =
        (backups.open(file, PASSWORD) as OpenedBackup.Ready).backup

    @Test
    fun `another phone has each part of the backup`() =
        runTest {
            val old = phone("old").fill().fillAssistant()
            val new = phone("new")
            val file = old.backups.create(PASSWORD).expectSuccess()

            assertEquals(DONE, new.backups.restore(new.opened(file)))

            assertEquals(old.visible(), new.visible())
            assertEquals(SECRETS, SECRETS.filter { it in new.logins() })
            val ids = listOf("home", "work", "lab").map { """"$it"""" }
            assertEquals("the restored profiles need new IDs", emptyList<String>(), ids.filter { it in new.logins() })
        }

    /** The registration, the last run and the last check are only true for the phone that made them. */
    @Test
    fun `the state of the old phone does not come to the new one`() =
        runTest {
            val new = phone("new")
            val file =
                phone("old")
                    .fill()
                    .fillAssistant()
                    .backups
                    .create(PASSWORD)
                    .expectSuccess()
            new.backups.restore(new.opened(file)).expectSuccess()

            with(new.files) {
                val work = profiles.active.first()!!.id
                val alerts = notifications.state(work).first()
                assertEquals(null to null, alerts.device to alerts.relayUrl)
                val refresh = offline.state(work).first()
                assertEquals(null to false, refresh.lastRun to refresh.hasStars)
                assertEquals(null, updates.state.first().checkedAt)
            }
        }

    @Test
    fun `the file and the log of the app have no secret in a form that anybody can read`() =
        runTest {
            val old = phone("old").fill().fillAssistant()
            val sealed =
                old.backups
                    .create(PASSWORD)
                    .expectSuccess()
                    .decodeToString()
            val plain = old.readable()
            old.backups.open("""{"format":1,"content":$plain""".encodeToByteArray(), PASSWORD)

            val secrets = SECRETS + MODEL_KEY
            assertEquals(secrets, secrets.filter { it in plain })
            val names = secrets + listOf("grafana.example.org", "node_load1", "web-1", "Home")
            assertEquals(emptyList<String>(), names.filter { it in sealed || it in old.logger.lines.joinToString() })
        }

    @Test
    fun `the profiles of the phone go with their data`() =
        runTest {
            val phone = phone("one").fill().fillAssistant()
            val file = phone.backups.create(PASSWORD).expectSuccess()
            val before = phone.visible()
            phone.files.notifications
                .updateState(LAB.id) { it.copy(receivers = setOf("later")) }
                .expectSuccess()

            assertEquals(DONE, phone.backups.restore(phone.opened(file)))

            assertEquals(before, phone.visible())
            assertEquals(
                ProfileNotifications(),
                phone.files.notifications
                    .state(LAB.id)
                    .first(),
            )
            assertFalse("later" in File(phone.directory, "files/settings/notifications.json").readText())
            assertEquals(
                emptySet<PendingEnd>(),
                phone.files.pendingEnds.ends
                    .first(),
            )
            assertFalse(File(phone.directory, "files/settings/restore-journal.json").exists())
        }

    /** A directory in the place of the new content stops the write, as a full storage does. */
    @Test
    fun `a file that cannot be written leaves all others as they were`() =
        runTest {
            val file =
                phone("old")
                    .fill()
                    .fillAssistant()
                    .backups
                    .create(PASSWORD)
                    .expectSuccess()
            val settings =
                listOf(
                    "appearance",
                    "app-lock",
                    "logs",
                    "offline",
                    "notifications",
                    "updates",
                    "alert-list",
                    "profiles",
                )
            val places =
                settings.map { "files/settings/$it.json.tmp" } + "files/settings/restore-journal.json.new" +
                    listOf("sessions", "queries", "silence-templates", "choices", "assistant")
                        .map { "no_backup/sealed/$it.tmp" }
            places.forEach { place ->
                val phone = phone(File(place).name)
                val before = phone.ownState()
                val backup = phone.opened(file)
                assertTrue(File(phone.directory, "$place/content").mkdirs())

                assertEquals(place, FULL, phone.backups.restore(backup))
                assertEquals(place, before, phone.visible())
            }
        }

    @Test
    fun `the next process takes back or completes what this one did not end`() =
        runTest {
            val old = phone("old").fill().fillAssistant()
            val file = old.backups.create(PASSWORD).expectSuccess()
            val own = phone("own").ownState()

            assertEquals(own, stateAfterEnd("leave", file) { onLeave = it })
            assertEquals(old.visible(), stateAfterEnd("forget", file) { onForget = it })
        }

    // The files of a process that runs cannot be opened again, so the next one gets a copy.
    private suspend fun stateAfterEnd(
        name: String,
        file: ByteArray,
        setEnd: BackupPhone.(() -> Unit) -> Unit,
    ): Map<String, Any?> {
        val masterKey = MemoryMasterKey()
        val phone = phone(name, masterKey)
        phone.ownState()
        phone.setEnd { throw ProcessEnded() }
        assertThrows(ProcessEnded::class.java) { runBlocking { phone.backups.restore(phone.opened(file)) } }
        phone.directory.copyRecursively(File(folder.root, "next-$name"))
        val next = phone("next-$name", masterKey)
        next.backups.recover().expectSuccess()
        assertFalse(File(next.directory, "files/settings/restore-journal.json").exists())
        return next.visible()
    }

    private suspend fun BackupPhone.ownState(): Map<String, Any?> {
        files.profiles.save(SAMPLE_PROFILE.copy(name = "Own")).expectSuccess()
        return visible()
    }

    /** The user cannot see from the file that the logins are missing. */
    @Test
    fun `a busy Keystore gives no backup`() =
        runTest {
            val masterKey = MemoryMasterKey()
            val old = phone("old", masterKey).fill().fillAssistant()
            old.directory.copyRecursively(File(folder.root, "next"))
            masterKey.isHidden = true
            val next = phone("next", masterKey)

            assertEquals(FULL, next.backups.create(PASSWORD))
        }

    @Test
    fun `a backup has no data that a pending end still has to delete`() =
        runTest {
            val old = phone("old").fill().fillAssistant()
            old.files.pendingEnds.add(PendingEnd(HOME.id, ProfileEnd.SIGNED_OUT))
            old.files.pendingEnds.add(PendingEnd(LAB.id, ProfileEnd.DELETED))

            val text = old.readable()

            val gone = listOf("Lab", "refresh-secret", "relay-secret", "account-secret", """"up"""", """"host"""")
            assertEquals(emptyList<String>(), gone.filter { it in text })
            val left = listOf("Work", "node_load1", "Reboot web-1")
            assertEquals(left, left.filter { it in text })
        }

    /** Only a changed file has it, because a phone turns the assistant off with the connection. */
    @Test
    fun `a choice of a connection that is not in the file is an assistant that is off`() =
        runTest {
            val old = phone("old").fill().fillAssistant()
            val text = old.readable()
            val changed = text.replaceFirst(oldValue = """"id":"cloud"""", newValue = """"id":"other"""")
            assertNotEquals(text, changed)
            val new = phone("new")
            val opened = new.backups.open(changed.encodeToByteArray(), null) as OpenedBackup.Ready

            new.backups.restore(opened.backup).expectSuccess()

            val work =
                new.files.profiles.active
                    .first()!!
                    .id
            val choice =
                new.files.assistant
                    .choice(work)
                    .first()
            assertEquals(null to "Be short.", choice.connection to choice.prompt)
        }

    /** The app could not read its own backup, and the user would have none. */
    @Test
    fun `a connection that no request can use does not stop the backup`() =
        runTest {
            val old = phone("old").fill().fillAssistant()
            old.files.assistant
                .save(MODEL.copy(id = ConnectionId("broken"), model = ""))
                .expectSuccess()
            val new = phone("new")
            val file = old.backups.create(PASSWORD).expectSuccess()

            new.backups.restore(new.opened(file)).expectSuccess()

            val ids =
                new.files.assistant.connections
                    .first()
                    .map { it.id }
            assertEquals(listOf(MODEL.id, ConnectionId("local")), ids)
        }

    /** The restore must be able to put them back, and the journal is the only place that has them then. */
    @Test
    fun `the journal of a restore has no key that anybody can read`() =
        runTest {
            val phone = phone("one").fill().fillAssistant()
            val file = phone.backups.create(PASSWORD).expectSuccess()
            val journal = File(phone.directory, "files/settings/restore-journal.json")
            var written = ""
            phone.onLeave = { written = journal.readBytes().decodeToString() }

            phone.backups.restore(phone.opened(file)).expectSuccess()

            assertEquals(true to false, written.isNotEmpty() to (MODEL_KEY in written))
        }
}
