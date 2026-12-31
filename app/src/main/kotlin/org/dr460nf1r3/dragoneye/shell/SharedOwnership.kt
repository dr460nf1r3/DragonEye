package org.dr460nf1r3.dragoneye.shell

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner
import org.dr460nf1r3.dragoneye.core.auth.owner.followedBy
import org.dr460nf1r3.dragoneye.core.auth.owner.isReplacedBy
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey

/** The state and the view model of the shared screen belong to this [number], as other screens to [Ownership]. */
@Serializable
internal data class SharedOwnership(
    val owners: List<ScreenOwner> = emptyList(),
    val isShared: Boolean = false,
    val number: Int = 0,
)

/** The only screen that can belong to all profiles. A list with a filter is from a link, and thus of one profile. */
internal fun SharedOwnership.has(screen: NavKey): Boolean =
    isShared && screen is AlertListKey && screen.isOfNavigationBar

/**
 * Another user, another Grafana or the deletion of one profile replaces the screen, because it knows something about
 * each of them. The end of a session does not, because the other profiles stay in use.
 */
internal fun SharedOwnership.passedTo(next: AllOwners): SharedOwnership {
    val known = owners.associateBy(ScreenOwner::profile)
    val isReplaced =
        owners.any { last -> next.owners.find { it.profile == last.profile }?.let(last::isReplacedBy) ?: true }
    return SharedOwnership(
        owners = next.owners.map { known[it.profile]?.followedBy(it) ?: it },
        isShared = next.isShared,
        number = if (isReplaced) number + 1 else number,
    )
}
