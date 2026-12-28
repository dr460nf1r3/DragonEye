package org.dr460nf1r3.dragoneye.shell

import kotlinx.serialization.Serializable

/**
 * The [owner] of the open screens. The state and the view model of a screen belong to its content key, which has the
 * [number] of the owner. The navigation thus deletes them when another owner follows.
 */
@Serializable
internal data class Ownership(
    val owner: ScreenOwner? = null,
    /** Who had the last session, while there is none. */
    val formerUser: String? = null,
    val number: Int = 0,
)

/** What somebody opens or types before a login is for this login, but not if another user had the last session. */
internal fun Ownership.passedTo(next: ScreenOwner): Ownership {
    val old = owner ?: ScreenOwner()
    val isSamePlace = old.profile == next.profile && old.server == next.server
    val lastUser = if (isSamePlace) old.user ?: formerUser else null
    val isSame =
        when {
            old.profile == null -> true
            !isSamePlace -> false
            old.user != null -> next.user == old.user
            else -> next.user == null || lastUser == null || next.user == lastUser
        }
    return Ownership(
        owner = next,
        formerUser = lastUser.takeIf { next.user == null },
        number = if (isSame) number else number + 1,
    )
}
