package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * Who the open screens belong to: the [user] of the active [profile], or null without a session. Another [server] can
 * have the same user name.
 */
@Immutable
@Serializable
data class ScreenOwner(
    val profile: ProfileId? = null,
    val server: String? = null,
    val user: String? = null,
)
