package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog

@Serializable
internal data class StoredQueries(
    val logs: Map<ProfileId, OwnedQueryLog> = emptyMap(),
)

/** The log of another user counts as empty, and the first change of the [owner] replaces it. */
internal fun StoredQueries.logOf(
    profile: ProfileId,
    owner: String?,
): QueryLog = logs[profile]?.takeIf { it.owner == owner }?.log ?: QueryLog()
