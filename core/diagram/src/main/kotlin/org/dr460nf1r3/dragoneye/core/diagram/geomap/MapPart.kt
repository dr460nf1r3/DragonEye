package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkRamp

/** What one layer draws, in units of the plane. */
@Immutable
internal sealed interface MapPart {
    data class Marks(
        val marks: List<MapMark>,
    ) : MapPart {
        val shown = ShownMarks(marks)
    }

    data class Tracks(
        val tracks: List<MapTrack>,
    ) : MapPart

    data class Shapes(
        val shapes: List<MapShape>,
    ) : MapPart

    /** Each of the [points] has a weight between 0 and 1. The [radius] and the [blur] are in dp. */
    data class Heat(
        val points: List<Offset>,
        val weights: List<Float>,
        val radius: Float,
        val blur: Float,
        val ramp: MarkRamp,
    ) : MapPart
}
