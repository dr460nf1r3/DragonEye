package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog

@Serializable
internal data class OwnedQueryLog(
    val owner: String,
    val log: QueryLog,
)
