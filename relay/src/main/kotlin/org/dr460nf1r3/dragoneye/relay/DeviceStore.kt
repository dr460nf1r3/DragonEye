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
    private val limit: Int = DEFAULT_LIMIT,
) : AutoCloseable {
    private val connection: Connection = openDatabase(file)

    /** The first start of the relay makes it. */
    val signingKey: SigningKey = connection.signingKey()

    /** False for a new device if the relay already has as many as the [limit]. */
    suspend fun save(
        id: DeviceId,
        endpoint: PushEndpoint,
        now: Instant,
    ): Boolean = change(SAVE, id.value, Json.encodeToString(endpoint), now.toEpochMilli(), limit) > 0

    /** The app registers each day, so a device from before the [oldest] time is lost or has no app any more. */
    suspend fun deleteBefore(oldest: Instant) {
        change("DELETE FROM device WHERE registered_at < ?", oldest.toEpochMilli())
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

    private suspend fun change(
        command: String,
        vararg values: Any,
    ): Int =
        withContext(dispatcher) {
            connection.prepareStatement(command).use { statement ->
                statement.setAll(*values)
                statement.executeUpdate()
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

    companion object {
        const val DEFAULT_LIMIT: Int = 100

        private const val SAVE =
            """
            INSERT INTO device (id, endpoint, registered_at)
            SELECT ?1, ?2, ?3
            WHERE (SELECT count(*) FROM device) < ?4 OR EXISTS (SELECT 1 FROM device WHERE id = ?1)
            ON CONFLICT (id) DO UPDATE SET endpoint = excluded.endpoint, registered_at = excluded.registered_at
            """
    }
}
