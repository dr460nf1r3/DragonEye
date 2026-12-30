package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** One restore that is not complete. */
@Serializable
internal data class RestoreRecord(
    /** The profiles have the same mark after the write that makes the restore valid. */
    val mark: String,
    val old: List<ProfileId>,
    val new: List<ProfileId>,
    /** The settings from before the restore, by the name of the part. */
    val settings: Map<String, JsonElement>,
)
