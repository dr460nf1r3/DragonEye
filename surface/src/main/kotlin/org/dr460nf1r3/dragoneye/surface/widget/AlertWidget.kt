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
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScene
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScenes
import org.dr460nf1r3.dragoneye.core.surface.WidgetPlace
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.surfaces
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

/** How many alerts of one profile fire. The area has the colour of the worst severity. */
@Stable
internal class AlertWidget : SurfaceWidget<AlertCounts>() {
    override fun SurfaceScenes.scenesOf(
        widget: Int,
        place: WidgetPlace,
    ): Flow<SurfaceScene<AlertCounts>> = alerts(widget, place)

    override fun sample(context: Context): SurfaceScene<AlertCounts> =
        SurfaceScene(
            profile = context.getString(R.string.surface_sample_profile),
            content =
                SurfaceContent.Current(
                    value = AlertCounts(mapOf(AlertSeverity.CRITICAL to 1, AlertSeverity.WARNING to 2)),
                    readAt = context.surfaces.clock().instant(),
                ),
            destination = null,
        )

    @Composable
    override fun Content(
        scene: SurfaceScene<AlertCounts>,
        text: SurfaceText,
        target: Intent,
    ) {
        val content = scene.content
        val title = scene.profile ?: LocalContext.current.getString(R.string.surface_alerts)
        val description = listOf(title, text.tile(content)).joinToString()
        val tone = toneOf(if (content is SurfaceContent.Current) content.value.worst() else null)
        WidgetFrame(tone, description, target) {
            when (content) {
                is SurfaceContent.Current -> {
                    Counts(counts = content.value, title = title, content = content, text = text, tone = tone)
                }

                is SurfaceContent.Stale -> {
                    Counts(counts = content.value, title = title, content = content, text = text, tone = tone)
                }

                is SurfaceContent.Missing -> {
                    WidgetMessage(text.reason(content.reason), tone)
                }
            }
        }
    }
}

@Composable
internal fun Counts(
    counts: AlertCounts,
    title: String,
    content: SurfaceContent<AlertCounts>,
    text: SurfaceText,
    tone: WidgetTone,
) {
    val old = content as? SurfaceContent.Stale
    if (isRow()) {
        val label = old?.let(text::shortAge) ?: LocalContext.current.getString(R.string.surface_firing)
        CountRow(counts = counts, label = label, isOld = old != null, tone = tone)
    } else {
        WidgetCard(tone = tone, title = title, age = text.age(content), isOld = old != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(counts.total.toString(), style = WidgetScale.hero(tone.content))
                Spacer(GlanceModifier.width(WidgetScale.spacing.partGap))
                Severities(counts = counts, text = text, tone = tone, isColored = old == null)
            }
        }
    }
}

@Composable
private fun CountRow(
    counts: AlertCounts,
    label: String,
    isOld: Boolean,
    tone: WidgetTone,
) {
    val size = GlanceModifier.size(WidgetScale.markSize)
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isOld) OldMark(tone, size) else SeverityMark(counts.worst(), tone, size)
        Spacer(GlanceModifier.width(WidgetScale.spacing.iconGap))
        Text(counts.total.toString(), style = WidgetScale.value(tone.content))
        Spacer(GlanceModifier.width(WidgetScale.spacing.iconGap))
        Text(label, style = WidgetScale.label(tone.content), maxLines = 2)
    }
}

@Composable
private fun Severities(
    counts: AlertCounts,
    text: SurfaceText,
    tone: WidgetTone,
    isColored: Boolean,
) {
    val isLarge = LocalSize.current.height >= WidgetScale.largeCard.height
    val shown = if (isLarge || counts.bySeverity.size <= FEW_LINES) counts.bySeverity.size else FEW_LINES - 1
    Column {
        if (counts.total == 0) {
            Text(LocalContext.current.getString(R.string.surface_firing), style = WidgetScale.title(tone.content))
        }
        counts.bySeverity.entries.take(shown).forEach { (severity, count) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isColored) {
                    SeverityMark(severity.look(), tone, GlanceModifier.size(WidgetScale.smallMarkSize))
                    Spacer(GlanceModifier.width(WidgetScale.spacing.lineGap))
                }
                Text(text.count(severity, count), style = WidgetScale.label(tone.content), maxLines = 1)
            }
        }
        val hidden =
            counts.bySeverity.values
                .drop(shown)
                .sum()
        if (hidden > 0) Text(text.more(hidden), style = WidgetScale.label(tone.content), maxLines = 1)
    }
}

// What fits between the title and the time of a small card.
private const val FEW_LINES = 2

internal fun AlertCounts.worst(): Severity = bySeverity.keys.minOrNull()?.look() ?: Severity.OK

private fun AlertSeverity.look(): Severity =
    when (this) {
        AlertSeverity.CRITICAL -> Severity.CRITICAL
        AlertSeverity.WARNING -> Severity.WARNING
        AlertSeverity.INFO -> Severity.INFO
        AlertSeverity.OTHER -> Severity.NEUTRAL
    }
