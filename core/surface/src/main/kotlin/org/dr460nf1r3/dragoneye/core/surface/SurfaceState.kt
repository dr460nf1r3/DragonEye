package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.Reading

/**
 * What the widgets and the tile show, and what the user chose for each widget. A widget has the number that Android
 * gave it. A file on the phone has this, so nothing in it can be secret.
 */
@Serializable
public data class SurfaceState(
    val widgets: Map<Int, WidgetChoice> = emptyMap(),
    val hasTile: Boolean = false,
    /** Whether a watch has the app, which shows each profile. */
    val hasWatch: Boolean = false,
    val alerts: Map<ProfileId, Reading<AlertCounts>> = emptyMap(),
    val stats: Map<Int, Reading<StatValues>> = emptyMap(),
) {
    val isUsed: Boolean get() = hasTile || hasWatch || widgets.isNotEmpty()
}
