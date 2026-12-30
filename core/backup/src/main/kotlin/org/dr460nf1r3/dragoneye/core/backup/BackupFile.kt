package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** Has either the [key] and the [sealed] text or the [content]. */
@Serializable
internal data class BackupFile(
    @SerialName("format")
    val version: Int = FORMAT,
    val key: KeyRecipe? = null,
    val sealed: SealedText? = null,
    val content: JsonElement? = null,
) {
    /** Without the content, because it has the logins. */
    override fun toString(): String = "BackupFile"
}
