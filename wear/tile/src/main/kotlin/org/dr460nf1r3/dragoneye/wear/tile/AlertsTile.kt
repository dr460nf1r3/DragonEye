package org.dr460nf1r3.dragoneye.wear.tile

import android.content.Context
import android.text.format.DateUtils
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.TileBuilders.Tile
import androidx.wear.tiles.tile
import androidx.wear.tiles.timeInterval
import androidx.wear.tiles.timeline
import androidx.wear.tiles.timelineEntry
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
    val next = glance.next
    val now = frame(context, glance.profile, glance.state)
    if (next == null) return tile(timeline(timelineEntry(now)))
    val end = next.from.toEpochMilli().milliseconds
    val current = timelineEntry(layout = now, validity = timeInterval(start = Duration.ZERO, end = end))
    return tile(timeline(current, timelineEntry(frame(context, glance.profile, next.state))))
}

private fun MaterialScope.frame(
    context: Context,
    profile: String?,
    state: WatchState,
): LayoutElement {
    val readAt = (state as? WatchState.Known)?.run { last.readAt }
    val oldTime = readAt?.takeIf { state is WatchState.Old }?.let { context.format(it, DAY_AND_TIME) }
    val time = readAt?.let { context.format(it, DateUtils.FORMAT_SHOW_TIME) }
    val bottom =
        when {
            oldTime == null -> time?.let { context.getString(R.string.tile_read_at, it) }
            state.counts.isEmpty() -> null
            else -> context.getString(state.words.title)
        }
    return primaryLayout(
        titleSlot = { text((profile ?: context.getString(R.string.tile_title)).layoutString) },
        mainSlot = { glanceContent(context, state, oldTime) },
        bottomSlot = bottom?.let { line -> { text(line.layoutString, typography = Typography.LABEL_SMALL) } },
        onClick = openApp(context),
    )
}

private fun Context.format(
    time: Instant,
    flags: Int,
): String = DateUtils.formatDateTime(this, time.toEpochMilli(), flags)
