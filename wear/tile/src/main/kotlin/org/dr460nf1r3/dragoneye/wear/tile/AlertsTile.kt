package org.dr460nf1r3.dragoneye.wear.tile

import android.content.Context
import android.text.format.DateUtils
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.TileBuilders.Tile
import androidx.wear.tiles.tile
import androidx.wear.tiles.timeInterval
import androidx.wear.tiles.timelineEntry
import org.dr460nf1r3.dragoneye.core.wear.WatchOverview
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

// The old layout can be on the display on another day.
private const val DAY_AND_TIME =
    DateUtils.FORMAT_SHOW_DATE or
        DateUtils.FORMAT_ABBREV_MONTH or
        DateUtils.FORMAT_NO_YEAR or
        DateUtils.FORMAT_SHOW_TIME

/** The system shows the entry with the shortest validity, so the old layout follows the current one by itself. */
internal fun MaterialScope.alertsTile(
    context: Context,
    glance: Glance,
): Tile {
    val frames = glance.timeline { frame(context, it) }
    val timeline = Timeline.Builder()
    frames.limited.forEach { (from, until, layout) ->
        val validity = timeInterval(start = from.sinceEpoch, end = until.sinceEpoch)
        timeline.addTimelineEntry(timelineEntry(layout = layout, validity = validity))
    }
    return tile(timeline.addTimelineEntry(timelineEntry(frames.last)).build())
}

private val Instant.sinceEpoch: Duration get() = toEpochMilli().milliseconds

private fun MaterialScope.frame(
    context: Context,
    overview: WatchOverview,
): LayoutElement {
    val doubt = overview.doubt
    val oldTime = overview.oldTime?.let { context.format(it, DAY_AND_TIME) }
    val time = overview.readAt?.let { context.format(it, DateUtils.FORMAT_SHOW_TIME) }
    val bottom =
        when {
            doubt == null -> time?.let { context.getString(R.string.tile_read_at, it) }
            overview.counts.isEmpty() -> null
            else -> context.getString(doubt.words.title)
        }
    return primaryLayout(
        titleSlot = { text(context.getString(R.string.tile_title).layoutString) },
        mainSlot = { glanceContent(context, overview, oldTime) },
        bottomSlot = bottom?.let { line -> { text(line.layoutString, typography = Typography.LABEL_SMALL) } },
        onClick = openApp(context),
    )
}

// Without current counts, the user must know from when the others are.
private val WatchOverview.oldTime: Instant?
    get() = if (isOld || counts.isEmpty()) (doubt as? WatchState.Old)?.run { last.readAt } else null

private fun Context.format(
    time: Instant,
    flags: Int,
): String = DateUtils.formatDateTime(this, time.toEpochMilli(), flags)
