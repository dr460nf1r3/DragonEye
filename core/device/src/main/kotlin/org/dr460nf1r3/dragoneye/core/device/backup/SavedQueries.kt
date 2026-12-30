package org.dr460nf1r3.dragoneye.core.device.backup

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog

/** The queries by the digest of their user, who has the same digest on another phone. */
@Serializable
internal data class SavedQueries(
    val users: Map<String, QueryLog>,
)
