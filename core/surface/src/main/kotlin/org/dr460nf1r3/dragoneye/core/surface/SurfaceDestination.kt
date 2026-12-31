package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.ProfileId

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

    /** The panel in full screen. */
    public data class PanelPage(
        override val profile: ProfileId,
        val uid: String,
        val panel: PanelKey,
    ) : SurfaceDestination
}
