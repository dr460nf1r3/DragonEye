package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistration
import java.nio.file.Path
import java.sql.Connection
import java.sql.ResultSet
import java.time.Instant

/**
 * The devices and the key with which the relay signs its messages. It is in the same file as the [OccurrenceStore],
 * but has its own connection, so the [dispatcher] must have only one thread.
 */
class DeviceStore(
    file: Path,
    dispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1),
    val limits: DeviceLimits = DeviceLimits(),
) : AutoCloseable {
    private val database = SerialDatabase(file, dispatcher)

    /** The first start of the relay makes it. */
    val signingKey: SigningKey = database.connection.signingKey()

    /** A device of the shared token moves to the [user], who now has an own token. No other device moves. */
    suspend fun save(
        user: RelayUser,
        id: DeviceId,
        registration: DeviceRegistration,
        now: Instant,
    ): SaveResult =
        database.transaction {
            refusalOf(user, id) ?: SaveResult.SAVED.also {
                change(
                    SAVE,
                    id.value,
                    user.id,
                    Json.encodeToString(registration.endpoint),
                    Json.encodeToString(registration.matchers),
                    now.toEpochMilli(),
                )
            }
        }

    private fun Connection.refusalOf(
        user: RelayUser,
        id: DeviceId,
    ): SaveResult? {
        val owner =
            read("SELECT * FROM relay_user WHERE id = (SELECT user_id FROM device WHERE id = ?)", id.value) { toUser() }
                .singleOrNull()
        val isKnown = owner?.id == user.id
        return when {
            numberOf("SELECT count(*) FROM relay_user WHERE id = ?", user.id) == 0 -> SaveResult.NO_USER
            owner != null && !isKnown && owner.login != RelayUser.Login.SHARED -> SaveResult.FOREIGN
            owner == null && numberOf("SELECT count(*) FROM device") >= limits.relay -> SaveResult.RELAY_IS_FULL
            !isKnown && numberOf(COUNT_OF_USER, user.id) >= limits.limitOf(user) -> SaveResult.USER_IS_FULL
            else -> null
        }
    }

    /** The app registers each day, so a device from before the [oldest] time is lost or has no app any more. */
    suspend fun deleteBefore(oldest: Instant) {
        database.run { change("DELETE FROM device WHERE registered_at < ?", oldest.toEpochMilli()) }
    }

    /** The devices of the users who can use one of the [logins]. */
    suspend fun receivers(logins: Set<RelayUser.Login>): List<Receiver> =
        database
            .run { read(RECEIVERS) { Receiver(toDevice(), toUser(), Json.decodeFromString(getString("filter"))) } }
            .filter { it.user.login in logins }

    suspend fun countOf(user: RelayUser): Int = database.run { numberOf(COUNT_OF_USER, user.id) }

    /** Does nothing for the device of another user. */
    suspend fun remove(
        user: RelayUser,
        id: DeviceId,
    ) {
        database.run { change("DELETE FROM device WHERE id = ? AND user_id = ?", id.value, user.id) }
    }

    /** Does nothing if the device has another endpoint or another user in the meantime. */
    suspend fun remove(device: Device) {
        database.run { change("DELETE FROM device WHERE $SAME", device.id.value, device.user, device.endpointText()) }
    }

    /** False after the end of the device or of its user, also if a command of the operator did it. */
    suspend operator fun contains(device: Device): Boolean =
        database.run {
            val key = "SELECT 1 FROM device WHERE $SAME"
            val rows = read(key, device.id.value, device.user, device.endpointText()) { getInt(1) }
            rows.isNotEmpty()
        }

    override fun close() {
        database.close()
    }

    private companion object {
        const val SAME = "id = ? AND user_id = ? AND endpoint = ?"
        const val COUNT_OF_USER = "SELECT count(*) FROM device WHERE user_id = ?"
        const val RECEIVERS =
            """
            SELECT relay_user.*, device.id AS device, user_id, endpoint, device.matchers AS filter
            FROM device JOIN relay_user ON relay_user.id = user_id
            ORDER BY device.id
            """
        const val SAVE =
            """
            INSERT INTO device (id, user_id, endpoint, matchers, registered_at) VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                user_id = excluded.user_id,
                endpoint = excluded.endpoint,
                matchers = excluded.matchers,
                registered_at = excluded.registered_at
            """

        fun Connection.numberOf(
            query: String,
            vararg values: Any,
        ): Int = read(query, *values) { getInt(1) }.single()

        fun ResultSet.toDevice(): Device =
            Device(
                id = DeviceId(getString("device")),
                user = getLong("user_id"),
                endpoint = Json.decodeFromString(getString("endpoint")),
            )

        fun Device.endpointText(): String = Json.encodeToString(endpoint)
    }
}
