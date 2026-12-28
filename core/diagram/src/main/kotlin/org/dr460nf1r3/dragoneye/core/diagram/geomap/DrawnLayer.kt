package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkName
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneItem

/** A layer with its data. The [places] are all points that the first view can depend on. */
internal data class DrawnLayer(
    val name: String,
    val parts: List<MapPart> = emptyList(),
    val items: List<PlaneItem> = emptyList(),
    val places: List<Offset> = emptyList(),
    val legend: List<MarkName> = emptyList(),
    val description: String = "",
    val notice: String? = null,
)
