package org.dr460nf1r3.dragoneye.surface.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidPath
import androidx.core.graphics.createBitmap
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider
import org.dr460nf1r3.dragoneye.core.chart.ChartPicture
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.colorOf
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.core.ui.status.outline

// Android refuses a widget with too many pixels, so the mark is not larger than it is on the screen.
private const val MARK_PIXELS = 72
private const val LINE_PIXELS = 18f
private const val DASH_GAP_PIXELS = 20f

/** The colours with a meaning, which are the ones of the app. The launcher changes between light and dark by itself. */
internal class WidgetColors(
    context: Context,
) {
    private val light = dynamicLightColorScheme(context)
    private val dark = dynamicDarkColorScheme(context)

    fun mark(severity: Severity): ColorProvider = provider { colorOf(severity) }

    fun container(severity: Severity): ColorProvider = provider { containerOf(severity).color }

    fun onContainer(severity: Severity): ColorProvider = provider { containerOf(severity).onColor }

    fun line(
        line: ChartPicture.Line,
        isOld: Boolean,
    ): ColorProvider = provider { line.colorIn(ChartPicture.Look(this, isOld)) }

    /** How a chart looks in the light theme and in the dark one. */
    fun looks(isOld: Boolean): List<ChartPicture.Look> = listOf(light, dark).map { ChartPicture.Look(it, isOld) }

    private fun provider(color: ColorScheme.() -> Color) = ColorProvider(day = light.color(), night = dark.color())
}

/** The shape of a status mark in the app. Glance cannot draw a path, so it is a picture that gets its colour later. */
internal fun Severity.toMark(): Bitmap =
    markOf { paint ->
        drawPath(outline(Size(width = width.toFloat(), height = height.toFloat())).asAndroidPath(), paint)
    }

/** The line of a series, as the legend of the app has it. */
internal fun lineShape(isDashed: Boolean): Bitmap =
    markOf { paint ->
        val top = (height - LINE_PIXELS) / 2
        val length = if (isDashed) (width - DASH_GAP_PIXELS) / 2 else width.toFloat()
        listOf(0f, width - length).distinct().forEach { left ->
            drawRoundRect(left, top, left + length, top + LINE_PIXELS, LINE_PIXELS / 2, LINE_PIXELS / 2, paint)
        }
    }

private fun markOf(draw: Canvas.(Paint) -> Unit): Bitmap {
    val bitmap = createBitmap(MARK_PIXELS, MARK_PIXELS)
    Canvas(bitmap).draw(Paint(Paint.ANTI_ALIAS_FLAG))
    return bitmap
}
