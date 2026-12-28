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
    val always =
        when (glance) {
            is Glance.Message -> frame(context) { message(context, glance) }
            is Glance.Counts -> counts(context, glance, isOld = true)
        }
    val end = (glance as? Glance.Counts)?.currentUntil ?: return tile(timeline(timelineEntry(always)))
    val current =
        timelineEntry(
            layout = counts(context, glance, isOld = false),
            validity = timeInterval(start = Duration.ZERO, end = end.toEpochMilli().milliseconds),
        )
    return tile(timeline(current, timelineEntry(always)))
}

private fun MaterialScope.counts(
    context: Context,
    glance: Glance.Counts,
    isOld: Boolean,
): LayoutElement {
    val bottom =
        if (isOld) {
            context.getString(R.string.tile_old)
        } else {
            context.getString(R.string.tile_read_at, context.format(glance.readAt, DateUtils.FORMAT_SHOW_TIME))
        }
    val oldTime = if (isOld) context.format(glance.readAt, DAY_AND_TIME) else null
    return frame(context = context, title = glance.profile, bottom = bottom) {
        glanceContent(context, glance, oldTime)
    }
}

private fun MaterialScope.frame(
    context: Context,
    title: String? = null,
    bottom: String? = null,
    content: MaterialScope.() -> LayoutElement,
): LayoutElement =
    primaryLayout(
        titleSlot = { text((title ?: context.getString(R.string.tile_title)).layoutString) },
        mainSlot = content,
        bottomSlot = bottom?.let { line -> { text(line.layoutString, typography = Typography.LABEL_SMALL) } },
        onClick = openApp(context),
    )

private fun Context.format(
    time: Instant,
    flags: Int,
): String = DateUtils.formatDateTime(this, time.toEpochMilli(), flags)
