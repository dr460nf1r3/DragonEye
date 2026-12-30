package org.dr460nf1r3.dragoneye.wear.tile

import android.content.Context
import android.graphics.drawable.Icon
import androidx.compose.ui.graphics.toArgb
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.WeightedElementsComplicationData
import org.dr460nf1r3.dragoneye.core.wear.WatchOverview

// One critical alert next to 300 warnings would be too small to see.
private const val LEAST_SHARE = 0.08f

// The manifest has the same types.
private val BUILDERS =
    mapOf(
        ComplicationType.WEIGHTED_ELEMENTS to Context::ring,
        ComplicationType.SHORT_TEXT to Context::shortText,
        ComplicationType.LONG_TEXT to Context::longText,
    )

/**
 * Null for a [type] that the manifest does not have. This is no timeline, because the watch face of a Pixel Watch
 * crashed with one.
 */
internal fun alertsComplication(
    context: Context,
    type: ComplicationType,
    overview: WatchOverview,
): ComplicationData? = context.complicationData(type, context.contentOf(overview))

internal fun Context.complicationData(
    type: ComplicationType,
    content: ComplicationContent,
): ComplicationData? = BUILDERS[type]?.invoke(this, content)

private fun Context.ring(content: ComplicationContent): ComplicationData {
    val palette = severityPalette()
    val least = content.parts.values.sum() * LEAST_SHARE
    val elements =
        content.parts.map { (severity, count) ->
            WeightedElementsComplicationData.Element(
                weight = count.toFloat().coerceAtLeast(least),
                color = palette.colorsFor(severity).mark.toArgb(),
            )
        }
    return WeightedElementsComplicationData
        .Builder(elements, contentDescription = content.description.plain())
        .setText(content.number.plain())
        .setMonochromaticImage(imageOf(content.icon))
        .setTapAction(openAppLater(this))
        .build()
}

private fun Context.shortText(content: ComplicationContent): ComplicationData =
    ShortTextComplicationData
        .Builder(text = content.number.plain(), contentDescription = content.description.plain())
        .setMonochromaticImage(imageOf(content.icon))
        .setTapAction(openAppLater(this))
        .build()

private fun Context.longText(content: ComplicationContent): ComplicationData {
    val description = sentences(content.name, content.description)
    return LongTextComplicationData
        .Builder(text = content.words.plain(), contentDescription = description.plain())
        .setTitle((content.name ?: content.doubt)?.plain())
        .setMonochromaticImage(imageOf(content.icon))
        .setTapAction(openAppLater(this))
        .build()
}

private fun Context.imageOf(icon: ComplicationIcon): MonochromaticImage =
    MonochromaticImage
        .Builder(Icon.createWithResource(this, icon.normal))
        .setAmbientImage(Icon.createWithResource(this, icon.dimmed))
        .build()

private fun String.plain(): ComplicationText = PlainComplicationText.Builder(this).build()
