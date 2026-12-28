package org.dr460nf1r3.dragoneye.core.chart.mark

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.color
import org.dr460nf1r3.dragoneye.core.chart.data.options
import org.dr460nf1r3.dragoneye.core.chart.data.ownColor
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.range
import org.dr460nf1r3.dragoneye.core.chart.data.thresholdRanges
import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.THRESHOLD_COLORS
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import java.time.ZoneId
import java.util.Locale

/** A field of a result with the texts and the colours that the dashboard gives its values, for a drawing elsewhere. */
@Immutable
public class ShownField internal constructor(
    private val content: PanelField,
    private val region: Region,
) {
    public val field: Field get() = content.field

    /** The name that a legend shows. */
    public val name: String get() = content.name

    /** The options of the panel and of its overrides together. */
    public val options: FieldOptions get() = content.options

    /** The colour of the field itself, which tells it from the others. */
    public val ownColor: MarkColor get() = MarkColor(content.ownColor())

    /** What the colours of the values mean, from the lowest one. Empty if they do not depend on the values. */
    public val scale: List<MarkName>
        get() {
            val mode = options.color?.mode ?: THRESHOLD_COLORS
            return when {
                content.display.isRamp -> {
                    listOf(content.range.min, content.range.max).map { limit ->
                        val shown = content.display.show(CellValue.Number(limit))
                        MarkName(name = shown.text, color = shown.color?.let(::MarkColor) ?: ownColor)
                    }
                }

                mode == THRESHOLD_COLORS -> {
                    thresholdRanges(options, region)
                        .takeIf { it.size > 1 }
                        .orEmpty()
                        .map { MarkName(name = it.text, color = MarkColor(it.color)) }
                }

                else -> {
                    emptyList()
                }
            }
        }

    /** Empty for a row that has no value. */
    public fun textAt(row: Int): String = shown(row).text

    /** A [number] that is calculated from the values of the field. */
    public fun textOf(number: Double): String = content.display.show(CellValue.Number(number)).text

    /** The colour of the value, or the one of the field if the value has no meaning. */
    public fun colorAt(row: Int): MarkColor = shown(row).color?.let(::MarkColor) ?: ownColor

    private fun shown(row: Int): DisplayText = content.display.show(field.column.cellAt(row))
}

/** All frames of the [data] in their order. The work can be long, so it is not for the main thread. */
public fun shownFrames(
    panel: Panel,
    data: PanelData,
    locale: Locale,
    zone: ZoneId,
): List<ShownFrame> {
    val region = Region(locale, zone)
    val fields = panelFields(panel, data, region).iterator()
    return data.frames.map { frame -> ShownFrame(frame, List(frame.fields.size) { ShownField(fields.next(), region) }) }
}
