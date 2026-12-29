package org.dr460nf1r3.dragoneye.core.diagram.geomap

import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkName
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownFrame
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.dr460nf1r3.dragoneye.core.diagram.dimension.FieldValues
import org.dr460nf1r3.dragoneye.core.diagram.dimension.angleAt
import org.dr460nf1r3.dragoneye.core.diagram.dimension.find
import org.dr460nf1r3.dragoneye.core.diagram.dimension.markOf

/**
 * What a [style] is for each row of a frame.
 * Ported from public/app/plugins/panel/geomap/style/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class StyleValues(
    private val style: MapStyle,
    frame: ShownFrame,
) {
    private val values = FieldValues(listOf(frame))
    private val colors = frame.find(style.color.field)
    private val color = markOf(style.color.fixed)
    private val sizes = values.scaleOf(style.size)
    private val angles = frame.find(style.rotation.field)
    private val texts = style.label?.run { values.fieldOf(text) }

    /** The fields that the user sees on the map. */
    val measured = listOfNotNull(colors, frame.find(style.size.field)).distinct()

    fun colorAt(row: Int): MarkColor? = if (colors == null) color else colors.colorAt(row)

    fun sizeAt(row: Int): Float = sizes.sizeAt(row).coerceAtLeast(0f)

    fun rotationAt(row: Int): Float = style.rotation.angleAt(row, angles)

    fun textAt(row: Int): String = if (texts == null) style.label?.run { text.fixed }.orEmpty() else texts.textAt(row)

    /** The colours of the values, or the one of the layer with its [name]. */
    fun legend(name: String): List<MarkName> = colors?.scale ?: listOfNotNull(color?.let { MarkName(name, it) })
}
