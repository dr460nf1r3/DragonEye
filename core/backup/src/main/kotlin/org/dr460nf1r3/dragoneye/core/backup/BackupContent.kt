package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

@Serializable
internal data class BackupContent(
    val version: String,
    @Serializable(InstantSerializer::class)
    val createdAt: Instant,
    /** By the name of the part. */
    val settings: Map<String, JsonElement>,
    val profiles: List<ProfileContent>,
    /** The place in the [profiles], because the file has no ID. */
    val active: Int? = null,
)
