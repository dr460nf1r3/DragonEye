package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog

@Serializable
internal data class StoredQueries(
    val logs: Map<ProfileId, QueryLog> = emptyMap(),
)
