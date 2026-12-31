package org.dr460nf1r3.dragoneye.surface.widget

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.unit.ColorProvider
import org.dr460nf1r3.dragoneye.core.chart.ChartPicture
import org.dr460nf1r3.dragoneye.core.look.Severity

/** The mark in front of a value: a [shape] that gets its [color] from the launcher. */
internal data class ValueMark(
    val shape: Bitmap,
    val color: ColorProvider,
)

@Composable
internal fun severityMark(
    severity: Severity,
    tone: WidgetTone,
): ValueMark {
    val shape = remember(severity) { severity.toMark() }
    return ValueMark(shape, tone.marks.mark(severity))
}

/** A line whose colour is a state has the shape of the state, so the difference does not depend on the colour alone. */
@Composable
internal fun lineMark(
    line: ChartPicture.Line,
    isOld: Boolean,
    tone: WidgetTone,
): ValueMark {
    val severity = line.severity?.takeUnless { isOld }
    if (severity != null) return severityMark(severity, tone)
    val shape = remember(line.isDashed) { lineShape(line.isDashed) }
    return ValueMark(shape, tone.marks.line(line, isOld))
}

@Composable
internal fun Mark(
    mark: ValueMark,
    modifier: GlanceModifier = GlanceModifier,
) {
    Image(
        provider = ImageProvider(mark.shape),
        contentDescription = null,
        colorFilter = ColorFilter.tint(mark.color),
        modifier = modifier,
    )
}
