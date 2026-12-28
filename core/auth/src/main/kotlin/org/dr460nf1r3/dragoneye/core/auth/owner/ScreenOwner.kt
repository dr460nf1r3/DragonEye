package org.dr460nf1r3.dragoneye.core.auth.owner

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * Who the open screens belong to: the [user] of the active [profile], or null without a session. Another [server] can
 * have the same user name.
 */
@Serializable
public data class ScreenOwner(
    public val profile: ProfileId? = null,
    public val server: String? = null,
    public val user: String? = null,
)

/** What somebody opens without a profile or before a login is for the [next] one. */
public fun ScreenOwner.isReplacedBy(next: ScreenOwner): Boolean =
    when {
        profile == null -> false
        !isInPlaceOf(next) -> true
        else -> user != null && next.user != null && user != next.user
    }

/** Remembers who had the last session as long as the [next] owner has none. */
public fun ScreenOwner.followedBy(next: ScreenOwner): ScreenOwner =
    if (next.user == null && isInPlaceOf(next)) this else next

private fun ScreenOwner.isInPlaceOf(next: ScreenOwner) = profile == next.profile && server == next.server
