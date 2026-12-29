package org.dr460nf1r3.dragoneye.core.diagram

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import java.time.ZoneId
import java.util.Objects

/**
 * What a dashboard gives to the picture of a [panel]. The [data] is only equal to itself, because a comparison of two
 * results would read all of their values on the main thread.
 */
@Immutable
public data class DiagramInput(
    val panel: Panel,
    val data: PanelData,
    val zone: ZoneId,
    val files: PanelFiles,
) {
    override fun equals(other: Any?): Boolean =
        other is DiagramInput && other.data === data && other.panel == panel && other.zone == zone &&
            other.files == files

    override fun hashCode(): Int = Objects.hash(System.identityHashCode(data), panel, zone, files)
}
