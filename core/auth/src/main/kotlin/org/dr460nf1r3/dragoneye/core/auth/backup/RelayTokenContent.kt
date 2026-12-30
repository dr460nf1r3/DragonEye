package org.dr460nf1r3.dragoneye.core.auth.backup

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret

/** The address of its relay is the one of the profile. */
@Serializable
internal data class RelayTokenContent(
    val token: Secret,
)
