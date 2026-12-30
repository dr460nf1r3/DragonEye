package org.dr460nf1r3.dragoneye.wear.tile

import android.content.Context
import androidx.compose.ui.graphics.toArgb
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.WeightedElementsComplicationData
import org.dr460nf1r3.dragoneye.core.look.Severity

internal val TYPES = listOf(ComplicationType.WEIGHTED_ELEMENTS, ComplicationType.SHORT_TEXT, ComplicationType.LONG_TEXT)

/** What a watch face gets, in a form that a test can compare. */
internal data class ShownComplication(
    val text: String,
    val description: String,
    /** Null if a picture is wrong, also the one for the dimmed display. */
    val icon: ComplicationIcon?,
    val title: String? = null,
    /** The parts of the ring in their order. Null for a type without a ring. */
    val parts: Map<Severity, Float>? = null,
)

internal fun ComplicationData.shownIn(context: Context): ShownComplication {
    fun ComplicationText.read() = getTextAt(context.resources, READ_AT).toString()

    fun shown(
        text: ComplicationText,
        description: ComplicationText,
        image: MonochromaticImage?,
    ) = ShownComplication(
        text = text.read(),
        description = description.read(),
        icon = image?.toIcon(),
    )

    return if (this is ShortTextComplicationData) {
        shown(text = text, description = checkNotNull(contentDescription), image = monochromaticImage)
    } else if (this is LongTextComplicationData) {
        shown(text = text, description = checkNotNull(contentDescription), image = monochromaticImage)
            .copy(title = title?.read())
    } else {
        val ring = this as WeightedElementsComplicationData
        val palette = context.severityPalette()
        val severities = Severity.entries.associateBy { palette.colorsFor(it).mark.toArgb() }
        val parts = ring.elements.associate { severities.getValue(it.color) to it.weight }
        shown(
            text = checkNotNull(ring.text),
            description = checkNotNull(ring.contentDescription),
            image = ring.monochromaticImage,
        ).copy(parts = parts)
    }
}

private fun MonochromaticImage.toIcon() =
    ComplicationIcon.entries.find { it.normal == image.resId && it.dimmed == ambientImage?.resId }
