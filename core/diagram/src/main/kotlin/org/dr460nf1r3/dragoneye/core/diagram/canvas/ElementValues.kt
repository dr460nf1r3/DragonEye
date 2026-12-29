package org.dr460nf1r3.dragoneye.core.diagram.canvas

import android.content.res.Resources
import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.dimension.FieldValues
import org.dr460nf1r3.dragoneye.core.diagram.dimension.lastRow
import org.dr460nf1r3.dragoneye.core.diagram.icon.SvgIcon
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneArea
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneFact
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneItem

private val ADDRESS = Regex("""^(?:[a-zA-Z][0-9A-Za-z_+.-]*:)?//+([^/?#]*).*|^([a-zA-Z][0-9A-Za-z_+.-]*):/.*""")

/**
 * Gives the elements of a canvas the newest [values]. The text of a metric value is ported from
 * public/app/features/canvas/elements/metricValue.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class ElementValues(
    private val values: FieldValues,
    private val words: Resources,
    private val icons: Map<String, SvgIcon>,
    private val images: Map<String, CanvasImage>,
) {
    fun drawn(
        id: String,
        element: CanvasElement,
        panel: Size,
    ): DrawnElement {
        val rect = element.place.within(panel)
        val figure = element.figure
        val label = figure.writing
        val image = element.image?.run { values.textOf(source) }
        val text =
            figure.shownText().ifEmpty { image?.takeIf { it !in images }?.let(::shortNameOf).orEmpty() }
        return DrawnElement(
            element = element,
            item =
                PlaneItem(
                    id = id,
                    title = label?.run { this.text.written } ?: element.name,
                    facts = factsOf(element, text),
                    area = PlaneArea.Box(rect.turned(element.place.rotation)),
                    note = noteOf(figure),
                ),
            rect = rect,
            fill = element.background?.let(values::colorOf),
            border =
                element.border.color
                    ?.let(values::colorOf)
                    ?.takeIf { element.border.width > 0 },
            text = text,
            color = (label?.color ?: (figure as? CanvasFigure.Icon)?.color)?.let(values::colorOf),
            image = image?.let(images::get),
            icon = (figure as? CanvasFigure.Icon)?.run { icons[values.textOf(path)] },
            lamps =
                (figure as? CanvasFigure.Server)
                    ?.run { DrawnElement.Lamps(status = values.colorOf(status), bulb = values.colorOf(bulb)) }
                    ?: DrawnElement.Lamps(),
        )
    }

    private fun CanvasFigure.shownText(): String =
        when (this) {
            is CanvasFigure.Shape -> label?.let { values.textOf(it.text) }.orEmpty()
            is CanvasFigure.Button -> values.textOf(label.text)
            is CanvasFigure.Metric -> metricOf(label.text)
            is CanvasFigure.Icon -> shortNameOf(values.textOf(path))
            is CanvasFigure.Other -> values.textOf(Dimension.Text(fixed = typeName, field = field))
            is CanvasFigure.Server -> ""
        }

    private fun metricOf(text: Dimension.Text): String {
        val shown = values.textOf(text)
        return when {
            text.field.isNullOrEmpty() -> shown
            values.find(text.field) == null -> words.getString(R.string.diagram_no_field)
            shown.isEmpty() -> words.getString(R.string.diagram_no_data)
            else -> shown
        }
    }

    private fun noteOf(figure: CanvasFigure): String =
        when (figure) {
            is CanvasFigure.Button -> words.getString(R.string.diagram_button)
            is CanvasFigure.Other -> figure.typeName
            is CanvasFigure.Icon, is CanvasFigure.Metric, is CanvasFigure.Server, is CanvasFigure.Shape -> ""
        }

    // Each field of the element with its value, and the host or the file of an image that is not there.
    private fun factsOf(
        element: CanvasElement,
        text: String,
    ): List<PlaneFact> {
        val label = element.figure.writing
        val own =
            label?.text?.field?.takeIf { it.isNotEmpty() }?.let {
                PlaneFact(name = values.find(it)?.name ?: it, value = text)
            }
        val fields =
            listOf(
                (element.figure as? CanvasFigure.Other)?.field,
                label?.color?.field,
                element.background?.field,
                element.border.color?.field,
            ) + element.figure.fieldColors.map { it.field }
        val bound =
            fields.mapNotNull(values::find).mapNotNull { field ->
                field.lastRow?.let { PlaneFact(name = field.name, value = field.textAt(it)) }
            }
        val missing =
            listOfNotNull(element.image?.source, (element.figure as? CanvasFigure.Icon)?.path)
                .mapNotNull { source -> values.textOf(source).takeIf { it !in images && it !in icons } }
                .map { PlaneFact(name = words.getString(R.string.diagram_image), value = shortNameOf(it)) }
        return (listOfNotNull(own) + bound + missing).distinct().filter { it.value.isNotEmpty() }
    }
}

internal val CanvasFigure.writing: CanvasFigure.Label?
    get() =
        when (this) {
            is CanvasFigure.Shape -> label
            is CanvasFigure.Metric -> label
            is CanvasFigure.Button -> label
            is CanvasFigure.Icon, is CanvasFigure.Other, is CanvasFigure.Server -> null
        }

internal val CanvasFigure.fieldColors: List<Dimension.Color>
    get() =
        when (this) {
            is CanvasFigure.Icon -> listOf(color)
            is CanvasFigure.Server -> listOf(status, bulb)
            is CanvasFigure.Button, is CanvasFigure.Metric, is CanvasFigure.Other, is CanvasFigure.Shape -> emptyList()
        }

/** The text itself, if it does not come from a field. */
internal val Dimension.Text.written: String? get() = fixed.takeIf { field == null && it.isNotBlank() }

internal fun shortNameOf(path: String) = foreignHostOf(path) ?: path.substringAfterLast('/')

/** The host of an address, from which the app loads nothing. Null for a path on the server of the profile. */
internal fun foreignHostOf(path: String): String? =
    ADDRESS
        .matchEntire(path.trim())
        ?.groupValues
        ?.drop(1)
        ?.firstOrNull { it.isNotEmpty() }
        ?.substringAfterLast('@')
