package org.dr460nf1r3.dragoneye.surface.widget

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.Text
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.surface.R

/** The area of a widget. The whole area is one target, and TalkBack reads the [description] in place of its parts. */
@Composable
internal fun WidgetFrame(
    tone: WidgetTone,
    description: String,
    target: Intent,
    content: @Composable () -> Unit,
) {
    val room = widgetRoom()
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier =
            GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(tone.container)
                .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                .clickable(actionStartActivity(target))
                .semantics { contentDescription = description }
                .padding(horizontal = room.horizontalPadding, vertical = room.verticalPadding),
    ) { content() }
}

/** Draws the [arrangement]. A card has its parts at the edges, and a row has them together in the middle. */
@Composable
internal fun WidgetParts(
    arrangement: Arrangement,
    tone: WidgetTone,
    isOld: Boolean,
    content: @Composable () -> Unit,
) {
    val room = widgetRoom()
    val (top, age) = arrangement.around
    Column(if (room.isRow) GlanceModifier.fillMaxWidth() else GlanceModifier.fillMaxSize()) {
        if (top != null) Text(top, style = room.topRole.style(tone.content), maxLines = 1)
        val space = if (room.isRow) GlanceModifier else GlanceModifier.defaultWeight()
        Box(contentAlignment = Alignment.CenterStart, modifier = space.fillMaxWidth()) { content() }
        if (age != null) AgeLine(age, isOld, tone)
    }
}

// Only an old value has the clock, so the difference does not depend on the colour alone.
@Composable
private fun AgeLine(
    age: String,
    isOld: Boolean,
    tone: WidgetTone,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isOld) {
            OldMark(tone, GlanceModifier.size(WidgetScale.smallMarkSize))
            Spacer(GlanceModifier.width(WidgetScale.spacing.lineGap))
        }
        Text(age, style = WidgetText.LABEL.style(tone.content))
    }
}

/**
 * One [value] with its mark in front of it. The clock takes the place of the mark of the [severity] if no other part
 * says that the value is old. The [aside] is behind the value, and [more] is at the end of the line.
 */
@Composable
internal fun ValueLine(
    value: String,
    step: WidgetText,
    tone: WidgetTone,
    severity: Severity?,
    hasClock: Boolean,
    aside: String? = null,
    more: String? = null,
    markSize: Dp = WidgetScale.smallMarkSize,
) {
    val width = if (more == null) GlanceModifier else GlanceModifier.fillMaxWidth()
    Row(width, verticalAlignment = Alignment.CenterVertically) {
        val mark = GlanceModifier.size(markSize)
        if (hasClock) {
            OldMark(tone, mark)
        } else if (severity != null) {
            SeverityMark(severity, tone, mark)
        }
        if (hasClock || severity != null) Spacer(GlanceModifier.width(markGap(step)))
        Text(value, style = step.style(tone.content), maxLines = 1)
        val space = if (more == null) GlanceModifier else GlanceModifier.defaultWeight()
        if (aside != null) Aside(aside, tone, space)
        if (more != null) Aside(more, tone)
    }
}

@Composable
private fun Aside(
    text: String,
    tone: WidgetTone,
    modifier: GlanceModifier = GlanceModifier,
) {
    Row(modifier) {
        Spacer(GlanceModifier.width(WidgetScale.spacing.iconGap))
        Text(text, style = WidgetText.LABEL.style(tone.content), maxLines = 1)
    }
}

/** The width of a [ValueLine] without its aside. */
internal fun WidgetRuler.lineWidth(
    value: String,
    step: WidgetText,
    markSize: Dp = WidgetScale.smallMarkSize,
): Dp = markSize + markGap(step) + width(value, step)

// A value as small as the text around it also has the gap of that text.
private fun markGap(step: WidgetText): Dp =
    if (step < WidgetText.SMALL) WidgetScale.spacing.iconGap else WidgetScale.spacing.lineGap

@Composable
internal fun OldMark(
    tone: WidgetTone,
    modifier: GlanceModifier = GlanceModifier,
) {
    Image(
        provider = ImageProvider(R.drawable.surface_old),
        contentDescription = null,
        colorFilter = ColorFilter.tint(tone.content),
        modifier = modifier,
    )
}

@Composable
internal fun SeverityMark(
    severity: Severity,
    tone: WidgetTone,
    modifier: GlanceModifier = GlanceModifier,
) {
    val mark = remember(severity) { ImageProvider(severity.toMark()) }
    Image(
        provider = mark,
        contentDescription = null,
        colorFilter = ColorFilter.tint(tone.marks.mark(severity)),
        modifier = modifier,
    )
}

/** A widget without a value: one sentence that says why. TalkBack reads all of it, also if its end has no space. */
@Composable
internal fun WidgetMessage(
    text: String,
    tone: WidgetTone,
) {
    val room = widgetRoom()
    val role = room.roleOf(text) ?: WidgetText.LABEL
    val lines = if (room.ruler.areWordsWhole(text, role, room.width)) room.lines(role) else 1
    Text(text, style = role.style(tone.content), maxLines = lines)
}
