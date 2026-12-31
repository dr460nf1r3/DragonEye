package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

/** The [counts] of the [content]. A row has the total, and a card also has the severities next to it. */
@Composable
internal fun Counts(
    counts: AlertCounts,
    title: String,
    content: SurfaceContent<AlertCounts>,
    text: SurfaceText,
    tone: WidgetTone,
) {
    if (widgetRoom().isRow) {
        CountRow(counts = counts, content = content, text = text, tone = tone)
    } else {
        CountCard(counts = counts, title = title, content = content, text = text, tone = tone)
    }
}

@Composable
private fun CountRow(
    counts: AlertCounts,
    content: SurfaceContent<AlertCounts>,
    text: SurfaceText,
    tone: WidgetTone,
) {
    val room = widgetRoom()
    val total = counts.total.toString()
    val label = LocalContext.current.getString(R.string.surface_firing)
    val isOld = content is SurfaceContent.Stale
    val markSize =
        listOf(WidgetScale.markSize, WidgetScale.smallMarkSize).firstOrNull { size ->
            room.ruler.lineWidth(total, WidgetText.SMALL, size) <= room.width
        } ?: WidgetScale.smallMarkSize
    val arrangement =
        room.arrange(text.rowChoices(label, content), largest = WidgetText.MEDIUM) { step ->
            room.ruler.lineWidth(total, step, markSize)
        }
    val left = room.width - room.ruler.lineWidth(total, arrangement.step, markSize) - WidgetScale.spacing.iconGap
    val isBeside = arrangement.around == Surroundings() && room.ruler.width(label, WidgetText.LABEL) <= left
    WidgetParts(arrangement, tone, isOld) {
        ValueLine(
            value = total,
            step = arrangement.step,
            tone = tone,
            mark = severityMark(counts.worst(), tone).takeUnless { isOld },
            hasClock = isOld && arrangement.around.age == null,
            aside = label.takeIf { isBeside },
            markSize = markSize,
        )
    }
}

@Composable
private fun CountCard(
    counts: AlertCounts,
    title: String,
    content: SurfaceContent<AlertCounts>,
    text: SurfaceText,
    tone: WidgetTone,
) {
    val room = widgetRoom()
    val total = counts.total.toString()
    val isOld = content is SurfaceContent.Stale
    val side = text.sideOf(counts, LocalContext.current.getString(R.string.surface_firing))
    val clockWidth = if (isOld) WidgetScale.smallMarkSize + WidgetScale.spacing.iconGap else 0.dp
    val markWidth = if (isOld) 0.dp else WidgetScale.smallMarkSize + WidgetScale.spacing.lineGap
    val sideWidth = side.maxOf { room.ruler.width(it.text, WidgetText.LABEL) } + markWidth
    val besideSide = { step: WidgetText ->
        clockWidth + room.ruler.width(total, step) + WidgetScale.spacing.partGap + sideWidth
    }
    val hasSide = besideSide(WidgetText.MEDIUM) <= room.width
    val arrangement =
        room.arrange(text.cardChoices(title, content)) { step ->
            if (hasSide) besideSide(step) else room.ruler.lineWidth(total, step)
        }
    WidgetParts(arrangement, tone, isOld) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ValueLine(
                value = total,
                step = arrangement.step,
                tone = tone,
                mark = severityMark(counts.worst(), tone).takeUnless { hasSide || isOld },
                hasClock = isOld && arrangement.around.age == null,
            )
            if (hasSide) {
                Spacer(GlanceModifier.width(WidgetScale.spacing.partGap))
                Column {
                    side.fitInto(room.lines(WidgetText.LABEL, arrangement.height), text).forEach { line ->
                        SeverityLine(line, tone, isColored = !isOld)
                    }
                }
            }
        }
    }
}

@Composable
private fun SeverityLine(
    line: SideLine,
    tone: WidgetTone,
    isColored: Boolean,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isColored && line.severity != null) {
            Mark(severityMark(line.severity, tone), GlanceModifier.size(WidgetScale.smallMarkSize))
            Spacer(GlanceModifier.width(WidgetScale.spacing.lineGap))
        }
        Text(line.text, style = WidgetText.LABEL.style(tone.content), maxLines = 1)
    }
}
