package org.dr460nf1r3.dragoneye.shell

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner
import org.dr460nf1r3.dragoneye.core.auth.owner.followedBy
import org.dr460nf1r3.dragoneye.core.auth.owner.isReplacedBy

/**
 * The [owner] of the open screens. The state and the view model of a screen belong to its content key, which has the
 * [number] of the owner. The navigation thus deletes them when another owner follows.
 */
@Serializable
internal data class Ownership(
    /** Has the user of the last session, also after its end. */
    val owner: ScreenOwner? = null,
    val hasSession: Boolean = false,
    val number: Int = 0,
    val shared: SharedOwnership = SharedOwnership(),
)

/** The end of the session closes the screens too. What opens after that stays only for the user of the last one. */
internal fun Ownership.passedTo(next: ScreenOwner): Ownership {
    val last = owner ?: ScreenOwner()
    val hasEnded = hasSession && next.user == null
    return Ownership(
        owner = last.followedBy(next),
        hasSession = next.user != null,
        number = if (hasEnded || last.isReplacedBy(next)) number + 1 else number,
        shared = shared,
    )
}
