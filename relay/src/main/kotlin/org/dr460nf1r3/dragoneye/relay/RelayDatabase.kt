package org.dr460nf1r3.dragoneye.relay

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermission.OTHERS_EXECUTE
import java.nio.file.attribute.PosixFilePermission.OTHERS_READ
import java.nio.file.attribute.PosixFilePermission.OTHERS_WRITE
import java.nio.file.attribute.PosixFilePermissions
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.util.Properties
import kotlin.io.path.exists
import kotlin.io.path.getPosixFilePermissions
import kotlin.io.path.setPosixFilePermissions

private val MIGRATIONS =
    listOf(
        listOf(
            """
            CREATE TABLE IF NOT EXISTS occurrence (
                id INTEGER PRIMARY KEY,
                fingerprint TEXT NOT NULL,
                started_at INTEGER NOT NULL,
                resolved_at INTEGER,
                notified_at INTEGER NOT NULL,
                labels TEXT NOT NULL,
                annotations TEXT NOT NULL,
                generator_url TEXT,
                UNIQUE (fingerprint, started_at)
            ) STRICT
            """.trimIndent(),
            "CREATE INDEX IF NOT EXISTS occurrence_start ON occurrence (started_at, id)",
        ),
        listOf(
            """
            CREATE TABLE device (
                id TEXT PRIMARY KEY,
                endpoint TEXT NOT NULL,
                registered_at INTEGER NOT NULL
            ) STRICT
            """.trimIndent(),
            """
            CREATE TABLE signing_key (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                public_key TEXT NOT NULL,
                private_key TEXT NOT NULL
            ) STRICT
            """.trimIndent(),
        ),
        listOf(
            """
            CREATE TABLE relay_user (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE,
                login TEXT NOT NULL,
                token_hash TEXT UNIQUE,
                groups TEXT NOT NULL DEFAULT '[]',
                matchers TEXT NOT NULL DEFAULT '[]',
                max_devices INTEGER,
                created_at INTEGER NOT NULL,
                seen_at INTEGER
            ) STRICT
            """.trimIndent(),
            "INSERT INTO relay_user (name, login, created_at) VALUES ('shared', 'SHARED', unixepoch() * 1000)",
            "ALTER TABLE device RENAME TO old_device",
            """
            CREATE TABLE device (
                id TEXT PRIMARY KEY,
                user_id INTEGER NOT NULL REFERENCES relay_user (id) ON DELETE CASCADE,
                endpoint TEXT NOT NULL,
                matchers TEXT NOT NULL DEFAULT '[]',
                registered_at INTEGER NOT NULL
            ) STRICT
            """.trimIndent(),
            """
            INSERT INTO device (id, user_id, endpoint, registered_at)
            SELECT old_device.id, relay_user.id, endpoint, registered_at FROM old_device, relay_user
            """.trimIndent(),
            "DROP TABLE old_device",
            "CREATE INDEX device_user ON device (user_id)",
        ),
    )

private val CONNECTION =
    Properties().apply {
        setProperty("foreign_keys", "true")
        setProperty("transaction_mode", "IMMEDIATE")
        setProperty("busy_timeout", "10000")
    }
private val OTHERS = setOf(OTHERS_READ, OTHERS_WRITE, OTHERS_EXECUTE)

/** For a new file with a secret. */
internal val OWNER_ONLY = PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"))

/**
 * Gives the [file] its newest tables. Each migration runs once, and the database stores how many of them it has. Never
 * change a migration, but add one. The first one also runs in a database from before them, which already has its
 * table. Other users of the machine cannot read the file, because who has it can wake each phone. The service and a
 * command can open it at the same time. A transaction thus begins with the lock for a write, and a migration reads the
 * version in it.
 */
internal fun openDatabase(file: Path): Connection {
    if (file.exists()) {
        file.setPosixFilePermissions(file.getPosixFilePermissions() - OTHERS)
    } else {
        Files.createFile(file, OWNER_ONLY)
    }
    val database = DriverManager.getConnection("jdbc:sqlite:$file", CONNECTION)
    val migration = runCatching { database.migrate() }
    return migration.onFailure { database.close() }.map { database }.getOrThrow()
}

internal fun PreparedStatement.setAll(vararg values: Any?) {
    values.forEachIndexed { index, value -> setObject(index + 1, value) }
}

/** Gives the number of the rows that changed. */
internal fun Connection.change(
    command: String,
    vararg values: Any?,
): Int =
    prepareStatement(command).use { statement ->
        statement.setAll(*values)
        statement.executeUpdate()
    }

internal fun <T : Any> Connection.read(
    query: String,
    vararg values: Any?,
    toItem: ResultSet.() -> T,
): List<T> =
    prepareStatement(query).use { statement ->
        statement.setAll(*values)
        statement.executeQuery().use { rows ->
            generateSequence { if (rows.next()) rows.toItem() else null }.toList()
        }
    }

/** Undoes all of the [work] if a part of it fails. */
internal fun <T> Connection.transaction(work: () -> T): T {
    autoCommit = false
    try {
        return work().also { commit() }
    } finally {
        rollback()
        autoCommit = true
    }
}

private fun Connection.migrate() {
    createStatement().use { it.execute("PRAGMA journal_mode = WAL") }
    transaction {
        val version = read("PRAGMA user_version") { getInt(1) }.single()
        check(version <= MIGRATIONS.size) {
            "The database is from a newer relay. Update this relay, or use another file."
        }
        createStatement().use { statement ->
            MIGRATIONS.drop(version).flatten().forEach(statement::execute)
            statement.execute("PRAGMA user_version = ${MIGRATIONS.size}")
        }
    }
}
