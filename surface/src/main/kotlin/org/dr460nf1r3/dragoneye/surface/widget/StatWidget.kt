package org.dr460nf1r3.dragoneye.surface.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.surface.StatValue
import org.dr460nf1r3.dragoneye.core.surface.StatValues
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScene
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScenes
import org.dr460nf1r3.dragoneye.core.surface.WidgetPlace
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.surfaces
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

/** The values of one stat panel. The area stays neutral, because a panel often has values with different thresholds. */
@Stable
internal class StatWidget : SurfaceWidget<StatValues>() {
    override fun SurfaceScenes.scenesOf(
        widget: Int,
        place: WidgetPlace,
    ): Flow<SurfaceScene<StatValues>> = stat(widget)

    override fun sample(context: Context): SurfaceScene<StatValues> =
        SurfaceScene(
            profile = context.getString(R.string.surface_sample_profile),
            content =
                SurfaceContent.Current(
                    value =
                        StatValues(
                            title = context.getString(R.string.surface_sample_panel),
                            values = listOf(StatValue(name = null, text = "42%", meaning = StatValue.Meaning.OK)),
                        ),
                    readAt = context.surfaces.clock().instant(),
                ),
            destination = null,
        )

    @Composable
    override fun Content(
        scene: SurfaceScene<StatValues>,
        text: SurfaceText,
        target: Intent,
    ) {
        val content = scene.content
        val stat =
            when (content) {
                is SurfaceContent.Current -> content.value
                is SurfaceContent.Stale -> content.value
                is SurfaceContent.Missing -> null
            }
        val tone = toneOf(Severity.NEUTRAL.takeIf { content is SurfaceContent.Current })
        val title = stat?.title ?: LocalContext.current.getString(R.string.surface_stat)
        WidgetFrame(tone, description = text.describe(title, stat, content), target = target) {
            if (content is SurfaceContent.Missing) {
                WidgetMessage(text.reason(content.reason), tone)
            } else if (stat != null) {
                Stat(stat = stat, content = content, text = text, tone = tone)
            }
        }
    }
}

/** TalkBack reads all values, also the ones without space. */
internal fun SurfaceText.describe(
    title: String,
    stat: StatValues?,
    content: SurfaceContent<StatValues>,
): String {
    val values = stat?.values.orEmpty().map { listOfNotNull(it.name, it.text).joinToString(" ") }
    val end = if (content is SurfaceContent.Missing) reason(content.reason) else age(content)
    return (listOf(title) + values + listOfNotNull(end)).joinToString()
}

@Composable
internal fun Stat(
    stat: StatValues,
    content: SurfaceContent<StatValues>,
    text: SurfaceText,
    tone: WidgetTone,
) {
    val old = content as? SurfaceContent.Stale
    if (isRow()) {
        StatRow(
            stat = stat,
            label = old?.let(text::shortAge) ?: stat.title,
            text = text,
            tone = tone,
            isOld = old != null,
        )
    } else {
        WidgetCard(tone = tone, title = stat.title, age = text.age(content), isOld = old != null) {
            StatLines(stat = stat, text = text, tone = tone, isColored = old == null)
        }
    }
}

@Composable
private fun StatRow(
    stat: StatValues,
    label: String,
    text: SurfaceText,
    tone: WidgetTone,
    isOld: Boolean,
) {
    Column {
        Text(label, style = WidgetScale.label(tone.content), maxLines = 1)
        StatLine(
            value = stat.values.firstOrNull(),
            text = text,
            tone = tone,
            isColored = !isOld,
            hidden = stat.values.size - 1,
        )
    }
}

// Shows as many values as fit. One value alone is large.
@Composable
private fun StatLines(
    stat: StatValues,
    text: SurfaceText,
    tone: WidgetTone,
    isColored: Boolean,
) {
    val single = stat.values.singleOrNull()
    if (single != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MeaningMark(single, tone, isColored)
            Text(single.shown(), style = WidgetScale.hero(tone.content), maxLines = 1)
        }
    } else {
        val lines = if (LocalSize.current.height >= WidgetScale.largeCard.height) StatValues.MAX_VALUES else 1
        Column {
            if (stat.values.isEmpty()) StatLine(value = null, text = text, tone = tone, isColored = isColored)
            stat.values.take(lines).forEach { value ->
                StatLine(
                    value = value,
                    text = text,
                    tone = tone,
                    isColored = isColored,
                    hidden = stat.values.size - lines,
                )
            }
        }
    }
}

@Composable
private fun StatLine(
    value: StatValue?,
    text: SurfaceText,
    tone: WidgetTone,
    isColored: Boolean,
    hidden: Int = 0,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (value == null) {
            Text(LocalContext.current.getString(R.string.surface_no_data), style = WidgetScale.title(tone.content))
        } else {
            MeaningMark(value, tone, isColored)
            Text(value.shown(), style = WidgetScale.value(tone.content), maxLines = 1)
            val name = value.name.takeIf { value.text != null }
            val rest = listOfNotNull(name, if (hidden > 0) text.more(hidden) else null).joinToString()
            if (rest.isNotEmpty()) {
                Spacer(GlanceModifier.width(WidgetScale.spacing.iconGap))
                Text(rest, style = WidgetScale.label(tone.content), maxLines = 1)
            }
        }
    }
}

@Composable
private fun MeaningMark(
    value: StatValue,
    tone: WidgetTone,
    isColored: Boolean,
) {
    val meaning = value.meaning?.takeIf { isColored } ?: return
    SeverityMark(Severity.valueOf(meaning.name), tone, GlanceModifier.size(WidgetScale.smallMarkSize))
    Spacer(GlanceModifier.width(WidgetScale.spacing.iconGap))
}

// A panel can show the names alone.
private fun StatValue.shown(): String = text ?: name.orEmpty()
