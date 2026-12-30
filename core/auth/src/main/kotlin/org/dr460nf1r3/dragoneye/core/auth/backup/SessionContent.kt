package org.dr460nf1r3.dragoneye.core.auth.backup

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.credential.Credential

/** A session in a backup. It has no copy of its profile, because the restored one has another ID. */
@Serializable
internal data class SessionContent(
    val login: String,
    val displayName: String?,
    val email: String?,
    val credential: Credential,
)
