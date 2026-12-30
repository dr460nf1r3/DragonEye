package org.dr460nf1r3.dragoneye.wear.tile

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.LayoutElementBuilders.Row
import androidx.wear.protolayout.layout.androidImageResource
import androidx.wear.protolayout.layout.box
import androidx.wear.protolayout.layout.column
import androidx.wear.protolayout.layout.imageResource
import androidx.wear.protolayout.layout.spacer
import androidx.wear.protolayout.material3.ButtonGroupDefaults.DEFAULT_SPACER_WIDTH_DP
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.icon
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.modifiers.LayoutModifier
import androidx.wear.protolayout.modifiers.contentDescription
import androidx.wear.protolayout.types.layoutString
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.look.MARK_ICON_SHARE
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.icon
import org.dr460nf1r3.dragoneye.core.look.look
import org.dr460nf1r3.dragoneye.core.look.shape
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.wear.WatchOverview
import org.dr460nf1r3.dragoneye.core.look.R as LookR

private const val MARK_SIZE = 32f

private const val MAX_COUNT = 999
private const val MESSAGE_LINES = 3

// More columns with more digits need a smaller font on a small display.
private const val WIDE_COLUMNS = 2
private const val WIDE_DIGITS = 2

internal fun Context.shorten(count: Int): String = if (count > MAX_COUNT) getString(R.string.tile_many) else "$count"

/** The counts, or the words for an overview without them. The [oldTime] is the one of old data. */
internal fun MaterialScope.glanceContent(
    context: Context,
    overview: WatchOverview,
    oldTime: String?,
): LayoutElement {
    val active = overview.counts
    val first = if (active.isEmpty()) words(context, overview.state.words) else listOf(counts(context, active))
    val below = oldTime?.let { old(context, it) } ?: overview.worst?.let { line(it.name ?: context.unnamed()) }
    return stack(first + listOfNotNull(below))
}

private fun MaterialScope.words(
    context: Context,
    words: StateWords,
): List<LayoutElement> = listOf(mark(context, words.mark), line(context.getString(words.title), MESSAGE_LINES))

private fun Context.unnamed(): String = getString(LookR.string.look_unnamed_alert)

private fun MaterialScope.old(
    context: Context,
    time: String,
): LayoutElement {
    val colors = colorScheme.toPalette(context).colorsFor(Severity.WARNING)
    return text(time.layoutString, typography = Typography.LABEL_MEDIUM, color = colors.mark.forLayout)
}

private fun MaterialScope.counts(
    context: Context,
    active: Map<AlertSeverity, Int>,
): LayoutElement {
    val numbers = active.mapValues { context.shorten(it.value) }
    val isTight = active.size > WIDE_COLUMNS && numbers.values.any { it.length > WIDE_DIGITS }
    val typography = if (isTight) Typography.LABEL_LARGE else Typography.NUMERAL_EXTRA_SMALL
    val columns =
        numbers.map { (severity, number) ->
            val label = context.getString(R.string.tile_count, context.getString(severity.title), number)
            column(
                mark(context, severity.look),
                text(number.layoutString, typography = typography, scalable = false),
                width = expand(),
                modifier = LayoutModifier.contentDescription(label),
            )
        }
    return Row
        .Builder()
        .setWidth(expand())
        .apply { columns.forEach(::addContent) }
        .build()
}

private fun MaterialScope.mark(
    context: Context,
    severity: Severity,
): LayoutElement {
    val colors = colorScheme.toPalette(context).colorsFor(severity)
    return box(
        picture(severity.shape, MARK_SIZE, colors.mark),
        picture(severity.icon, MARK_SIZE * MARK_ICON_SHARE, colors.onMark),
    )
}

private fun MaterialScope.picture(
    @DrawableRes drawable: Int,
    size: Float,
    color: Color,
): LayoutElement =
    icon(
        resource = imageResource(androidImageResource(drawable)),
        width = dp(size),
        height = dp(size),
        tintColor = color.forLayout,
    )

private fun MaterialScope.line(
    line: String,
    maxLines: Int = 1,
): LayoutElement = text(line.layoutString, typography = Typography.LABEL_MEDIUM, maxLines = maxLines)

private fun stack(parts: List<LayoutElement>): LayoutElement {
    val gap = spacer(height = dp(DEFAULT_SPACER_WIDTH_DP))
    val spaced = parts.flatMap { listOf(gap, it) }.drop(1)
    return Column
        .Builder()
        .setWidth(expand())
        .apply { spaced.forEach(::addContent) }
        .build()
}
