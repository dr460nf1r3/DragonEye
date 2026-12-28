package org.dr460nf1r3.dragoneye.wear.tile

import android.content.Context
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationDataTimeline
import androidx.wear.watchface.complications.datasource.TimeInterval
import androidx.wear.watchface.complications.datasource.TimelineEntry
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.icon
import org.dr460nf1r3.dragoneye.core.look.look
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import java.time.Instant

/** The later state is the default, so the watch face changes to it by itself when the current one ends. */
internal fun alertsComplication(
    context: Context,
    glance: Glance,
): ComplicationDataTimeline {
    val now = context.shortText(glance.state)
    val next = glance.next ?: return ComplicationDataTimeline(now, emptyList())
    val current = TimelineEntry(TimeInterval(start = Instant.EPOCH, end = next.from), now)
    return ComplicationDataTimeline(context.shortText(next.state), listOf(current))
}

// An old zero is no good news, so it has no number.
private fun Context.shortText(state: WatchState): ShortTextComplicationData {
    val counts = state.counts
    return if (counts.isEmpty()) withoutCount(state) else active(counts, isOld = state is WatchState.Old)
}

private fun Context.withoutCount(state: WatchState): ShortTextComplicationData {
    val words = state.words
    return shortText(
        text = if (state is WatchState.Empty) "0" else getString(R.string.complication_none),
        description = getString(words.title),
        mark = words.mark,
    )
}

internal fun Context.active(
    counts: Map<AlertSeverity, Int>,
    isOld: Boolean,
): ShortTextComplicationData {
    val total = counts.values.sum()
    val text = shorten(total)
    val description = resources.getQuantityString(R.plurals.complication_active, total, total)
    return if (isOld) {
        shortText(
            text = getString(R.string.complication_old_count, text),
            description = getString(R.string.complication_old, description),
            mark = Severity.NEUTRAL,
        )
    } else {
        shortText(text = text, description = description, mark = counts.keys.first().look)
    }
}

private fun Context.shortText(
    text: String,
    description: String,
    mark: Severity,
): ShortTextComplicationData =
    ShortTextComplicationData
        .Builder(text = text.plain(), contentDescription = description.plain())
        .setMonochromaticImage(MonochromaticImage.Builder(Icon.createWithResource(this, mark.icon)).build())
        .setTapAction(openAppLater(this))
        .build()

private fun String.plain(): ComplicationText = PlainComplicationText.Builder(this).build()
