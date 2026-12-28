package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.sql.Connection
import java.sql.DriverManager
import java.time.Duration
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.concurrent.thread
import kotlin.io.path.getPosixFilePermissions
import kotlin.io.path.setPosixFilePermissions

class RelayDatabaseTest {
    @get:Rule
    val folder = TemporaryFolder()
    private lateinit var file: Path

    @Before
    fun nameFile() {
        file = folder.root.toPath().resolve("relay.db")
    }

    /** This is the file of the relay before it had devices. */
    @Test
    fun `an old database keeps its history and gets the devices`() =
        runTest {
            raw {
                val columns =
                    listOf(
                        "id INTEGER PRIMARY KEY",
                        "fingerprint TEXT NOT NULL",
                        "started_at INTEGER NOT NULL",
                        "resolved_at INTEGER",
                        "notified_at INTEGER NOT NULL",
                        "labels TEXT NOT NULL",
                        "annotations TEXT NOT NULL",
                        "generator_url TEXT",
                        "UNIQUE (fingerprint, started_at)",
                    )
                run("CREATE TABLE occurrence (${columns.joinToString()}) STRICT")
                run("CREATE INDEX occurrence_start ON occurrence (started_at, id)")
                val start = NOW.toEpochMilli()
                val labels = """{"alertname":"Old"}"""
                run("INSERT INTO occurrence VALUES (1, 'a', $start, NULL, $start, '$labels', '{}', NULL)")
            }

            DeviceStore(file).use { it.save(PHONE, SUBSCRIPTION, NOW) }

            OccurrenceStore(file).use { store ->
                val names = store.find(LAST_DAY).occurrences.map { it.labels["alertname"] }
                assertEquals(listOf("Old"), names)
            }
            DeviceStore(file).use { assertEquals(listOf(PHONE), it.all().map(Device::id)) }
        }

    /** The phones do not register again before the next day, so a lost device would get no alert until then. */
    @Test
    fun `an update from the shared token loses no device`() =
        runTest {
            val old = List(100) { Triple(DeviceId.random(), PushEndpoint.Fcm("fid$it"), NOW.toEpochMilli() - it) }
            raw {
                run("CREATE TABLE device (id TEXT PRIMARY KEY, endpoint TEXT NOT NULL, registered_at INTEGER NOT NULL)")
                run("CREATE TABLE signing_key (id INTEGER PRIMARY KEY, public_key TEXT, private_key TEXT)")
                old.forEach { (id, endpoint, time) ->
                    val text = Json.encodeToString<PushEndpoint>(endpoint)
                    run("INSERT INTO device VALUES ('${id.value}', '$text', $time)")
                }
                run("PRAGMA user_version = 2")
            }

            DeviceStore(file).use { devices ->
                val expected = old.map { (id, endpoint) -> Device(id, SHARED.id, endpoint) }.toSet()
                assertEquals(expected, devices.all().toSet())
                assertEquals(setOf(SHARED), devices.receivers(EACH_LOGIN).map(Receiver::user).toSet())

                devices.deleteBefore(NOW - Duration.ofMillis(49))
                assertEquals("Each device keeps its time", 50, devices.countOf(SHARED))
            }
        }

    /** The operator removes this user, so an update or a start of the relay must not bring it back. */
    @Test
    fun `the user of the shared token comes only one time`() =
        runTest {
            asOperator(folder.root.toPath()) { remove("shared") }

            asOperator(folder.root.toPath()) {
                assertNull(shared())
                newUser("anna")
                assertEquals("An ID is never used again", 2L, named("anna").id)
            }
        }

    /** The service and a command of the operator can start at the same time. */
    @Test
    fun `two programs can open an old database at the same time`() {
        repeat(times = 20) { round ->
            file = folder.root.toPath().resolve("relay$round.db")
            raw { run("PRAGMA journal_mode = WAL") }
            val failures = ConcurrentLinkedQueue<Throwable>()
            List(2) { thread { runCatching(::openAndClose).onFailure(failures::add) } }.forEach(Thread::join)

            assertEquals(emptyList<Throwable>(), failures.toList())
        }
    }

    /** An older relay does not know what a newer one stored, and must not change it. */
    @Test
    fun `does not open the database of a newer relay`() {
        raw { run("PRAGMA user_version = 99") }

        val error = assertThrows(IllegalStateException::class.java) { openAndClose() }

        assertEquals("The database is from a newer relay. Update this relay, or use another file.", error.message)
    }

    /** The endpoints and the key of the relay are enough to wake each phone. */
    @Test
    fun `other users of the machine cannot read the file`() {
        openAndClose()
        assertEquals("rw-------", permissions())

        file.setPosixFilePermissions(PosixFilePermissions.fromString("rw-r--r--"))
        openAndClose()
        assertEquals("rw-r-----", permissions())
    }

    private fun openAndClose() {
        openDatabase(file).use { assertFalse(it.isClosed) }
    }

    private fun permissions() = PosixFilePermissions.toString(file.getPosixFilePermissions())

    private fun raw(work: Connection.() -> Unit) {
        DriverManager.getConnection("jdbc:sqlite:$file").use(work)
    }

    private fun Connection.run(command: String) {
        createStatement().use { it.execute(command) }
    }
}
