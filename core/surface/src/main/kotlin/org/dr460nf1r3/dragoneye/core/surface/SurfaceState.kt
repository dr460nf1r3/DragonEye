package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import java.time.Instant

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
    /** The last actions of the watch by their ID, each with the time until which its message could count again. */
    val watchActions: Map<
        String,
        @Serializable(InstantSerializer::class)
        Instant,
    > = emptyMap(),
    /** The profiles whose content must still go from the watch, each with the problem that it then shows. */
    val watchDebts: Map<ProfileId, ReadProblem?> = emptyMap(),
    /** The profiles with an answer of the server that did not get to the watch. */
    val watchUpdates: Set<ProfileId> = emptySet(),
    val alerts: Map<ProfileId, Reading<AlertCounts>> = emptyMap(),
    val stats: Map<Int, Reading<StatValues>> = emptyMap(),
    val charts: Map<Int, Reading<StoredChart>> = emptyMap(),
) {
    val isUsed: Boolean get() = hasTile || hasWatch || widgets.isNotEmpty()
}
