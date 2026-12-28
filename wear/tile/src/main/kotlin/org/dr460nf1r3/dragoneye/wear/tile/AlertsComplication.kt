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
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.icon
import org.dr460nf1r3.dragoneye.core.look.look
import java.time.Instant

/** The old count is the default, so the watch face changes to it by itself when the current one ends. */
internal fun alertsComplication(
    context: Context,
    glance: Glance,
): ComplicationDataTimeline =
    when (glance) {
        is Glance.Message -> {
            val none = context.getString(R.string.complication_none)
            timeline(
                context.shortText(
                    text = none,
                    description = context.getString(glance.text),
                    mark = Severity.NEUTRAL,
                ),
            )
        }

        is Glance.Counts -> {
            val validity = glance.currentUntil?.let { TimeInterval(start = Instant.EPOCH, end = it) }
            timeline(context.old(glance), validity?.let { TimelineEntry(it, context.current(glance)) })
        }
    }

private fun timeline(
    always: ShortTextComplicationData,
    current: TimelineEntry? = null,
) = ComplicationDataTimeline(always, listOfNotNull(current))

private fun Context.old(glance: Glance.Counts): ShortTextComplicationData =
    shortText(
        text = getString(R.string.complication_old_count, shorten(glance.total)),
        description = getString(R.string.complication_old, describe(glance)),
        mark = Severity.NEUTRAL,
    )

internal fun Context.current(glance: Glance.Counts): ShortTextComplicationData {
    val worst = glance.active.keys.firstOrNull()
    return shortText(
        text = shorten(glance.total),
        description = describe(glance),
        mark = worst?.look ?: Severity.OK,
    )
}

private fun Context.describe(glance: Glance.Counts): String =
    resources.getQuantityString(R.plurals.complication_active, glance.total, glance.total)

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
