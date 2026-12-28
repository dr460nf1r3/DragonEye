package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * Who can see the queries in the open screens: the [user] of the active [profile], or null without a session. Another
 * [server] can have the same user name.
 */
@Immutable
@Serializable
data class QueryOwner(
    val profile: ProfileId? = null,
    val server: String? = null,
    val user: String? = null,
)

private fun QueryOwner.isFor(next: QueryOwner): Boolean = profile == next.profile && server == next.server

/** A text that somebody writes before the login is for this login, and without a profile there is no text. */
internal fun QueryOwner.canPassTo(next: QueryOwner): Boolean =
    when {
        profile == null -> true
        isFor(next) -> user == null || user == next.user
        else -> false
    }
