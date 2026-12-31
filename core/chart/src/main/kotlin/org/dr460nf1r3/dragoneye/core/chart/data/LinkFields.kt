package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.FieldDisplay
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.fieldName
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

private val NO_RANGE = Bounds(min = 0.0, max = 1.0)

/** For a frame that the app calculated from the result. The links of a value can have the other values of its row. */
internal fun Frame.linkFields(region: Region): List<PanelField> {
    val all = mutableListOf<PanelField>()
    return fields.mapIndexedTo(all) { index, field ->
        PanelField(
            field = field,
            frame = this,
            name = fieldName(field = field, frame = this, allFrames = listOf(this), options = field.options),
            index = index,
            display = FieldDisplay(options = field.options, range = NO_RANGE, region = region),
            ofFrame = { all },
        )
    }
}
