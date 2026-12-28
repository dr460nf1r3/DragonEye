package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.withoutHistory

@Serializable
internal data class StoredQueries(
    /** From a version that did not store the user. They belong to the one who has the session. */
    val logs: Map<ProfileId, QueryLog> = emptyMap(),
    /** The logs of each profile with the digest of their user. */
    val users: Map<ProfileId, Map<String, QueryLog>> = emptyMap(),
)

internal fun StoredQueries.logOf(
    profile: ProfileId,
    user: String,
): QueryLog = users[profile]?.get(user) ?: logs[profile] ?: QueryLog()

/** The history of another user does not stay when the [user] writes one. */
internal fun StoredQueries.with(
    profile: ProfileId,
    user: String,
    log: QueryLog,
): StoredQueries {
    val others = users[profile].orEmpty().minus(user).withoutHistories()
    return StoredQueries(logs - profile, users + (profile to others + (user to log)))
}

/** Without a [user], nobody knows who made the queries of an older version, so they go. */
internal fun StoredQueries.withoutHistory(
    profile: ProfileId,
    user: String?,
): StoredQueries {
    val own = user?.let { mapOf(it to logOf(profile, it)) }.orEmpty()
    val rest = (users[profile].orEmpty() + own).withoutHistories()
    return StoredQueries(logs - profile, if (rest.isEmpty()) users - profile else users + (profile to rest))
}

internal fun StoredQueries.without(profile: ProfileId) = StoredQueries(logs - profile, users - profile)

private fun Map<String, QueryLog>.withoutHistories() =
    mapValues { (_, log) -> log.withoutHistory() }.filterValues { it != QueryLog() }
