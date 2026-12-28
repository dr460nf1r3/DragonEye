package org.dr460nf1r3.dragoneye.relay

import kotlinx.serialization.json.Json
import java.sql.ResultSet

/** The name of the user for the access token of the relay, which all phones used before the relay knew its users. */
internal const val SHARED_NAME = "shared"

/** Who sends a request, and what the operator set for this user. */
data class RelayUser(
    /** The only value of a user that the log can have. */
    val id: Long,
    val name: String,
    val login: Login,
    val limits: UserLimits = UserLimits(),
) {
    /** How a user proves who it is. The database has the name of the entry. */
    enum class Login {
        /** With the access token in the configuration of the relay. */
        SHARED,

        /** With an own token, of which the relay has only the hash. */
        TOKEN,
    }
}

/** The columns of the table `relay_user`. */
internal fun ResultSet.toUser(): RelayUser =
    RelayUser(
        id = getLong("id"),
        name = getString("name"),
        login = RelayUser.Login.valueOf(getString("login")),
        limits =
            UserLimits(
                groups = Json.decodeFromString(getString("groups")),
                matchers = Json.decodeFromString(getString("matchers")),
                maxDevices = getInt("max_devices").takeUnless { wasNull() },
            ),
    )
