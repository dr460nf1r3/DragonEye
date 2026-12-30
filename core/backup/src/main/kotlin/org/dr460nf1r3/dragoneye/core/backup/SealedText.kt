package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.Serializable

/** The bytes are in Base64. */
@Serializable
internal data class SealedText(
    val nonce: String,
    val content: String,
)
