package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.text.Text
import org.dr460nf1r3.dragoneye.core.chart.ChartPicture
import org.dr460nf1r3.dragoneye.core.surface.StatValue
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

/** The first line, the last values and the chart. A chart without a value says so. */
@Composable
internal fun ChartParts(
    picture: ChartPicture,
    content: SurfaceContent<ChartPicture>,
    text: SurfaceText,
    tone: WidgetTone,
) {
    val room = widgetRoom()
    val isOld = content is SurfaceContent.Stale
    val noData = LocalContext.current.getString(R.string.surface_no_data)
    val values = picture.values().ifEmpty { listOf(StatValue(name = null, text = noData, meaning = null)) }
    val arrangement = room.arrangeChart(title = picture.title, values = values, content = content, text = text)
    val marks = picture.lines.map { line -> lineMark(line, isOld, tone) }
    val hasClock = isOld && arrangement.head.age == null
    Column(GlanceModifier.fillMaxSize()) {
        Head(arrangement.head, isOld, tone)
        when (val shown = arrangement.values) {
            is ChartValues.Single -> {
                ValueLine(
                    value = shown.line.value.shown(),
                    step = shown.line.step,
                    tone = tone,
                    mark = marks.firstOrNull(),
                    hasClock = hasClock,
                    aside = shown.line.name,
                    more = shown.line.more,
                )
            }

            is ChartValues.Grid -> {
                shown.rows.forEachIndexed { index, row ->
                    Values(
                        row = row,
                        columns = shown.columns,
                        step = shown.step,
                        tone = tone,
                        hasClock = hasClock && index == 0,
                        markOf = { cell -> cell.line?.let(marks::getOrNull) },
                    )
                }
            }
        }
        if (arrangement.chart != null && picture.lines.isNotEmpty()) {
            Spacer(GlanceModifier.height(WidgetScale.spacing.lineGap))
            ChartImage(
                picture = picture,
                space = DpSize(width = room.width, height = arrangement.chart),
                hasAxes = arrangement.hasAxes,
                isOld = isOld,
                tone = tone,
            )
        }
    }
}

@Composable
private fun Head(
    head: ChartHead,
    isOld: Boolean,
    tone: WidgetTone,
) {
    val style = WidgetText.TITLE.style(tone.content)
    val title: @Composable (GlanceModifier) -> Unit = { modifier ->
        Text(text = head.title.orEmpty(), modifier = modifier, style = style, maxLines = 1)
    }
    if (head.isAgeBelow) {
        title(GlanceModifier)
        AgeLine(head.age.orEmpty(), isOld, tone)
    } else {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (head.title != null) title(GlanceModifier.defaultWeight())
            if (head.title != null && head.age != null) Spacer(GlanceModifier.width(WidgetScale.spacing.iconGap))
            if (head.age != null) AgeLine(head.age, isOld, tone)
        }
    }
}

// Each place has the same width, also in a row that is not full.
@Composable
private fun Values(
    row: ChartValues.Row,
    columns: Int,
    step: WidgetText,
    tone: WidgetTone,
    hasClock: Boolean,
    markOf: (ChartValues.Cell) -> ValueMark?,
) {
    Row(GlanceModifier.fillMaxWidth()) {
        repeat(columns) { column ->
            if (column > 0) Spacer(GlanceModifier.width(WidgetScale.spacing.iconGap))
            Column(GlanceModifier.defaultWeight()) {
                val cell = row.cells.getOrNull(column)
                if (cell != null) {
                    ValueLine(
                        value = cell.text,
                        step = step,
                        tone = tone,
                        mark = markOf(cell),
                        hasClock = hasClock && column == 0,
                    )
                    Text(cell.name.orEmpty(), style = WidgetText.LABEL.style(tone.content), maxLines = 1)
                }
            }
        }
    }
}

/** The last value of each line, as the text of a stat widget has it. */
internal fun ChartPicture.values(): List<StatValue> =
    lines.map { StatValue(name = it.name, text = it.value, meaning = null) }
