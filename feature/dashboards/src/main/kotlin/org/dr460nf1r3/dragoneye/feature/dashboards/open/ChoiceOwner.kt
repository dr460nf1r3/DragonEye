package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** Whose choices an open dashboard has. The values of a variable can be names of hosts, so nobody else gets them. */
@Serializable
internal data class ChoiceOwner(
    val profile: ProfileId,
    val address: String,
    /** Null without a session. The next user can then still be the same one. */
    val user: String?,
)

/** This owner with what [next] knows about it. Null if [next] is somebody else. */
internal fun ChoiceOwner.continuedBy(next: ChoiceOwner): ChoiceOwner? {
    val isSameUser = user == null || next.user == null || user == next.user
    return copy(user = user ?: next.user).takeIf { isSameUser && it.copy(user = next.user) == next }
}
