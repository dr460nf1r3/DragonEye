package org.dr460nf1r3.dragoneye.shell

import kotlinx.serialization.Serializable

/** The last known users of the profiles by their digests, and how many [changes] of a user there were. */
@Serializable
internal data class SeenUsers(
    val active: String? = null,
    val owners: Map<String, String> = emptyMap(),
    val changes: Int = 0,
)

/** A profile without a user keeps its last one, because usually the same user signs in again. */
internal fun SeenUsers.after(
    active: String?,
    owners: Map<String, String?>,
): SeenUsers {
    val known = owners.mapNotNull { (profile, owner) -> owner?.let { profile to it } }.toMap()
    val hasNewUser = known.any { (profile, owner) -> isOther(last = this.owners[profile], now = owner) }
    val hasNewProfile = isOther(last = this.active, now = active)
    return SeenUsers(
        active = active,
        owners = this.owners.filterKeys(owners::containsKey) + known,
        changes = if (hasNewUser || hasNewProfile) changes + 1 else changes,
    )
}

private fun isOther(
    last: String?,
    now: String?,
): Boolean = last != null && last != now
