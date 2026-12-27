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
    )
private val OTHERS = setOf(OTHERS_READ, OTHERS_WRITE, OTHERS_EXECUTE)
private val OWNER_ONLY = PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"))

/**
 * Gives the [file] its newest tables. Each migration runs once, and the database stores how many of them it has. Never
 * change a migration, but add one. The first one also runs in a database from before them, which already has its table.
 * Other users of the machine cannot read the file, because who has it can wake each phone.
 */
internal fun openDatabase(file: Path): Connection {
    if (file.exists()) {
        file.setPosixFilePermissions(file.getPosixFilePermissions() - OTHERS)
    } else {
        Files.createFile(file, OWNER_ONLY)
    }
    val database = DriverManager.getConnection("jdbc:sqlite:$file")
    val migration = runCatching { database.migrate() }
    return migration.onFailure { database.close() }.map { database }.getOrThrow()
}

internal fun PreparedStatement.setAll(vararg values: Any?) {
    values.forEachIndexed { index, value -> setObject(index + 1, value) }
}

/** Undoes all of the [work] if a part of it fails. */
internal fun Connection.transaction(work: () -> Unit) {
    autoCommit = false
    try {
        work()
        commit()
    } finally {
        rollback()
        autoCommit = true
    }
}

private fun Connection.migrate() {
    val version =
        createStatement().use { statement ->
            statement.execute("PRAGMA journal_mode = WAL")
            statement.executeQuery("PRAGMA user_version").use { it.getInt(1) }
        }
    check(version <= MIGRATIONS.size) {
        "The database is from a newer relay. Update this relay, or use another file."
    }
    transaction {
        createStatement().use { statement ->
            MIGRATIONS.drop(version).flatten().forEach(statement::execute)
            statement.execute("PRAGMA user_version = ${MIGRATIONS.size}")
        }
    }
}
