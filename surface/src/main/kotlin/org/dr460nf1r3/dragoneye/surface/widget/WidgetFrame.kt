package org.dr460nf1r3.dragoneye.surface.widget

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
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
import androidx.glance.text.TextStyle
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
                .padding(if (isRow()) WidgetScale.spacing.itemGap else WidgetScale.spacing.cardPadding),
    ) { content() }
}

@Composable
@ReadOnlyComposable
internal fun isRow(): Boolean = LocalSize.current.height < WidgetScale.card.height

@Composable
@ReadOnlyComposable
internal fun isLarge(): Boolean = LocalSize.current.height >= WidgetScale.largeCard.height

/** The style of the most important value. On a small card, an old value gives space to the reason below it. */
@Composable
@ReadOnlyComposable
internal fun mainStyle(
    tone: WidgetTone,
    isOld: Boolean,
): TextStyle = if (isOld && !isLarge()) WidgetScale.value(tone.content) else WidgetScale.hero(tone.content)

/** The [title] at the top, the [age] at the bottom, and the [content] between them. */
@Composable
internal fun WidgetCard(
    tone: WidgetTone,
    title: String,
    age: String?,
    isOld: Boolean,
    content: @Composable () -> Unit,
) {
    Column(GlanceModifier.fillMaxSize()) {
        Text(title, style = WidgetScale.title(tone.content), maxLines = 1)
        Box(contentAlignment = Alignment.CenterStart, modifier = GlanceModifier.defaultWeight().fillMaxWidth()) {
            content()
        }
        if (age != null) AgeLine(age, isOld, tone)
    }
}

// Only an old value has the clock, so the difference does not depend on the colour alone. Its reason is at the end and
// needs a second line on a small card.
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
        Text(age, style = WidgetScale.label(tone.content), maxLines = 2)
    }
}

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

/** A widget without a value: one sentence that says why. */
@Composable
internal fun WidgetMessage(
    text: String,
    tone: WidgetTone,
) {
    Text(text, style = WidgetScale.title(tone.content), maxLines = 2)
}
