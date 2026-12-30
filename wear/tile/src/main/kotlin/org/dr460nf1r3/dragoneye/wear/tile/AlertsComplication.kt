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
import org.dr460nf1r3.dragoneye.core.wear.WatchOverview
import org.dr460nf1r3.dragoneye.core.wear.WatchState

/** The last content is the default, so the watch face changes to it by itself when the others end. */
internal fun alertsComplication(
    context: Context,
    glance: Glance,
): ComplicationDataTimeline {
    val contents = glance.timeline { context.shortText(it) }
    val limited =
        contents.limited.map { (from, until, data) -> TimelineEntry(TimeInterval(start = from, end = until), data) }
    return ComplicationDataTimeline(contents.last, limited)
}

// An old zero is no good news, so it has no number.
private fun Context.shortText(overview: WatchOverview): ShortTextComplicationData {
    val counts = overview.counts
    return if (counts.isEmpty()) withoutCount(overview.state) else active(counts, overview.isOld, overview.doubt)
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
    isOld: Boolean = false,
    doubt: WatchState? = null,
): ShortTextComplicationData {
    val total = counts.values.sum()
    val text = shorten(total)
    val description = resources.getQuantityString(R.plurals.complication_active, total, total)
    val mark = if (isOld) Severity.NEUTRAL else counts.keys.first().look
    if (doubt == null) return shortText(text = text, description = description, mark = mark)
    return shortText(
        text = getString(R.string.complication_doubt_count, text),
        description = getString(R.string.complication_doubt, description, getString(doubt.words.title)),
        mark = mark,
    )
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
