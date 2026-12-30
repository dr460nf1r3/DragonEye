package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.Serializable

/** How a password becomes the key. The [salt] is in Base64. */
@Serializable
internal data class KeyRecipe(
    val salt: String,
    val rounds: Int,
)
