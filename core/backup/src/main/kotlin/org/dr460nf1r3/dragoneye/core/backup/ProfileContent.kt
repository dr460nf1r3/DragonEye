package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
internal data class ProfileContent(
    val profile: ProfileEntry,
    /** By the name of the part. */
    val parts: Map<String, JsonElement>,
) {
    /** Without the content, because it has the login. */
    override fun toString(): String = "ProfileContent"
}
