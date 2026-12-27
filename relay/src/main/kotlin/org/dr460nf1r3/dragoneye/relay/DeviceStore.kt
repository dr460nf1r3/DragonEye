package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import java.nio.file.Path
import java.sql.Connection
import java.sql.ResultSet
import java.time.Instant

/**
 * The devices and the key with which the relay signs its messages. It is in the same file as the [OccurrenceStore], but
 * has its own connection, so the [dispatcher] must have only one thread.
 */
class DeviceStore(
    file: Path,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1),
) : AutoCloseable {
    private val connection: Connection = openDatabase(file)

    suspend fun save(
        id: DeviceId,
        endpoint: PushEndpoint,
        now: Instant,
    ) {
        change(SAVE, id.value, Json.encodeToString(endpoint), now.toEpochMilli())
    }

    suspend fun all(): List<Device> =
        read("SELECT id, endpoint FROM device ORDER BY id") {
            Device(DeviceId(getString("id")), Json.decodeFromString(getString("endpoint")))
        }

    suspend fun count(): Int = read("SELECT count(*) FROM device") { getInt(1) }.single()

    suspend fun remove(id: DeviceId) {
        change("DELETE FROM device WHERE id = ?", id.value)
    }

    /** Does nothing if the device has another endpoint in the meantime. */
    suspend fun remove(device: Device) {
        change(
            "DELETE FROM device WHERE id = ? AND endpoint = ?",
            device.id.value,
            Json.encodeToString(device.endpoint),
        )
    }

    suspend operator fun contains(device: Device): Boolean = device in all()

    /** The same key each time. The first call makes it. */
    suspend fun signingKey(): SigningKey {
        val stored = storedKey()
        if (stored != null) return stored
        val (public, private) = SigningKey.generate().toTexts()
        change("INSERT OR IGNORE INTO signing_key VALUES (1, ?, ?)", public, private)
        return checkNotNull(storedKey()) { "The database did not store the key of the relay" }
    }

    private suspend fun storedKey(): SigningKey? =
        read("SELECT public_key, private_key FROM signing_key") {
            SigningKey.parse(public = getString("public_key"), private = getString("private_key"))
        }.singleOrNull()

    private suspend fun change(
        command: String,
        vararg values: Any,
    ) {
        withContext(dispatcher) {
            connection.prepareStatement(command).use { statement ->
                statement.setAll(*values)
                statement.executeUpdate()
            }
        }
    }

    private suspend fun <T : Any> read(
        query: String,
        toItem: ResultSet.() -> T,
    ): List<T> =
        withContext(dispatcher) {
            connection.createStatement().use { statement ->
                statement.executeQuery(query).use { rows ->
                    generateSequence { if (rows.next()) rows.toItem() else null }.toList()
                }
            }
        }

    override fun close() {
        connection.close()
    }

    private companion object {
        const val SAVE =
            """
            INSERT INTO device (id, endpoint, registered_at) VALUES (?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET endpoint = excluded.endpoint, registered_at = excluded.registered_at
            """
    }
}
