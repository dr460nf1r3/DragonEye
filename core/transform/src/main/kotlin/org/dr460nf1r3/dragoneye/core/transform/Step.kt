package org.dr460nf1r3.dragoneye.core.transform

import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer.Zones
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/** One transformation with its options. */
internal fun interface Step {
    /** Throws a [TransformationProblem] if the frames do not fit the options. */
    fun apply(
        frames: List<Frame>,
        zones: Zones,
    ): List<Frame>
}
