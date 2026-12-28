package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.model.Outcome
import java.time.ZoneId

/** Changes the result of a panel as its transformations say. The work can be long, so it is not for the main thread. */
public interface PanelTransformer {
    /** The IDs of the [transformations] that the app does not have. */
    public fun missingIn(transformations: List<Transformation>): List<String>

    /**
     * The texts in the [transformations] have no variables any more. If the app does not have one of them, the result
     * is the [data] with the names of the missing ones, because the result of a part of them could look correct.
     */
    public fun transform(
        data: PanelData,
        transformations: List<Transformation>,
        zones: Zones,
    ): Outcome<PanelData>

    /**
     * The zone of the [panel], and that of the [device], which a transformation can name. The [tables] are the files
     * with the names of places, by their paths. A file that did not load is not there.
     */
    public data class Zones(
        val panel: ZoneId,
        val device: ZoneId,
        val tables: Map<String, String> = emptyMap(),
    )
}
