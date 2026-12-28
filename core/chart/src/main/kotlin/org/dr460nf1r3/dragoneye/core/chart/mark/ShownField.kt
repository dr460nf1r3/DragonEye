package org.dr460nf1r3.dragoneye.core.chart.mark

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.color
import org.dr460nf1r3.dragoneye.core.chart.data.options
import org.dr460nf1r3.dragoneye.core.chart.data.ownColor
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.text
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
) {
    public val field: Field get() = content.field

    /** The name that a legend shows. */
    public val name: String get() = content.name

    /** The options of the panel and of its overrides together. */
    public val options: FieldOptions get() = content.options

    /** The colour of the field itself, which tells it from the others. */
    public val ownColor: MarkColor get() = MarkColor(content.ownColor())

    /** Empty for a row that has no value. */
    public fun textAt(row: Int): String = shown(row).text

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
    val fields = panelFields(panel, data, Region(locale, zone)).iterator()
    return data.frames.map { frame -> ShownFrame(frame, List(frame.fields.size) { ShownField(fields.next()) }) }
}
