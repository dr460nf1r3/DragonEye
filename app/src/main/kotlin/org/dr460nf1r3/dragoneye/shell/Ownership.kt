package org.dr460nf1r3.dragoneye.shell

import kotlinx.serialization.Serializable

/**
 * The [owner] of the open screens with queries. The state and the view model of a screen belong to its content key,
 * which has the [number] of the owner. The navigation thus deletes them when another owner follows.
 */
@Serializable
internal data class Ownership(
    val owner: QueryOwner? = null,
    val number: Int = 0,
)

internal fun Ownership.passedTo(next: QueryOwner): Ownership {
    val isSame = owner == null || owner.canPassTo(next)
    return Ownership(owner = next, number = if (isSame) number else number + 1)
}
