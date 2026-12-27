package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.sql.Connection
import java.sql.DriverManager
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
