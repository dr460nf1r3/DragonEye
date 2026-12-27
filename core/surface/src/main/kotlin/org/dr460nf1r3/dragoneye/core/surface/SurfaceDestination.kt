package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/** The screen that a tap on a surface opens. */
public sealed interface SurfaceDestination {
    /** Null means the profile that is active at the time of the tap. */
    public val profile: ProfileId?

    public data class Alerts(
        override val profile: ProfileId?,
    ) : SurfaceDestination

    public data object NewSilence : SurfaceDestination {
        override val profile: ProfileId? get() = null
    }

    public data class Dashboard(
        override val profile: ProfileId,
        val uid: String,
    ) : SurfaceDestination
}

/**
 * Makes the profile of the [destination] active, because each screen shows the active one. False means that the profile
 * does not exist now, and then the screen of another profile must not open in its place.
 */
public suspend fun ProfileStore.enter(destination: SurfaceDestination): Boolean {
    val id = destination.profile ?: return active.first() != null
    val isKnown = profiles.first().any { it.id == id }
    if (isKnown && active.first()?.id != id) activate(id)
    return isKnown
}
