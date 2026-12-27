package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import java.nio.file.Path
import java.sql.Connection
import java.time.Duration
import java.time.Instant

/**
 * The users of the relay. The service and the commands of the operator use it at the same time, each in its own
 * process, so nothing of it stays in the memory.
 */
class UserStore(
    file: Path,
    dispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1),
) : AutoCloseable {
    private val database = SerialDatabase(file, dispatcher)

    /** Null after the operator removed it. */
    internal suspend fun shared(): RelayUser? = find(column = "login", value = RelayUser.Login.SHARED.name)

    internal suspend fun withToken(token: RelayToken): RelayUser? = find(column = "token_hash", value = token.hash)

    suspend fun all(): List<UserSummary> =
        database.run {
            read("SELECT *, (SELECT count(*) FROM device WHERE user_id = relay_user.id) AS devices FROM relay_user") {
                UserSummary(
                    user = toUser(),
                    devices = getInt("devices"),
                    seenAt = getLong("seen_at").takeUnless { wasNull() }?.let(Instant::ofEpochMilli),
                )
            }
        }

    /** Writes at most one time per minute for each user. */
    suspend fun sawAt(
        user: RelayUser,
        now: Instant,
    ) {
        val time = now.toEpochMilli()
        database.run {
            change(
                "UPDATE relay_user SET seen_at = ?1 WHERE id = ?2 AND (seen_at IS NULL OR seen_at < ?3)",
                time,
                user.id,
                time - PRECISION.toMillis(),
            )
        }
    }

    /** The [publish] gets the token before the end of the transaction, so there is no user if it fails. */
    internal suspend fun add(
        name: String,
        limits: UserLimits,
        now: Instant,
        publish: (RelayToken) -> Unit,
    ) {
        val token = RelayToken.random()
        database.transaction {
            val count = change(ADD, name, token.hash, now.toEpochMilli())
            require(count > 0) { "There is already a user $name" }
            save(name, limits)
            publish(token)
        }
    }

    suspend fun changeLimits(
        name: String,
        change: (UserLimits) -> UserLimits,
    ) {
        database.transaction { save(name, change(userNamed(name).limits)) }
    }

    /** Also removes the devices, because the reason can be a lost phone. */
    internal suspend fun renewToken(
        name: String,
        publish: (RelayToken) -> Unit,
    ) {
        val token = RelayToken.random()
        database.transaction {
            val user = userNamed(name)
            require(user.login == RelayUser.Login.TOKEN) {
                "The token of $name is in the file of DRAGONEYE_RELAY_ACCESS_TOKEN_FILE. Change that file."
            }
            change("DELETE FROM device WHERE user_id = ?", user.id)
            change("UPDATE relay_user SET token_hash = ? WHERE id = ?", token.hash, user.id)
            publish(token)
        }
    }

    /** The devices are deleted with the user, by the foreign key of their table. */
    suspend fun remove(name: String) {
        database.transaction { change("DELETE FROM relay_user WHERE id = ?", userNamed(name).id) }
    }

    private suspend fun find(
        column: String,
        value: String,
    ): RelayUser? =
        database.run { read("SELECT * FROM relay_user WHERE $column = ?", value) { toUser() }.singleOrNull() }

    override fun close() {
        database.close()
    }

    private companion object {
        val PRECISION: Duration = Duration.ofMinutes(1)
        const val ADD =
            """
            INSERT INTO relay_user (name, login, token_hash, created_at) VALUES (?, 'TOKEN', ?, ?)
            ON CONFLICT (name) DO NOTHING
            """

        fun Connection.userNamed(name: String): RelayUser =
            requireNotNull(read("SELECT * FROM relay_user WHERE name = ?", name) { toUser() }.singleOrNull()) {
                "There is no user $name"
            }

        fun Connection.save(
            name: String,
            limits: UserLimits,
        ) {
            change(
                "UPDATE relay_user SET groups = ?, matchers = ?, max_devices = ? WHERE name = ?",
                Json.encodeToString(limits.groups),
                Json.encodeToString(limits.matchers),
                limits.maxDevices,
                name,
            )
        }
    }
}
