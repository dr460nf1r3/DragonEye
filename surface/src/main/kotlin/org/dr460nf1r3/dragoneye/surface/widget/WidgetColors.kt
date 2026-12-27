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
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.colorOf
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.core.ui.status.outline

// Android refuses a widget with too many pixels, so the mark is not larger than it is on the screen.
private const val MARK_PIXELS = 72

/** The colours with a meaning, which are the ones of the app. The launcher changes between light and dark by itself. */
internal class WidgetColors(
    context: Context,
) {
    private val light = dynamicLightColorScheme(context)
    private val dark = dynamicDarkColorScheme(context)

    fun mark(severity: Severity): ColorProvider = provider { colorOf(severity) }

    fun container(severity: Severity): ColorProvider = provider { containerOf(severity).color }

    fun onContainer(severity: Severity): ColorProvider = provider { containerOf(severity).onColor }

    private fun provider(color: ColorScheme.() -> Color) = ColorProvider(day = light.color(), night = dark.color())
}

/** The shape of a status mark in the app. Glance cannot draw a path, so it is a picture that gets its colour later. */
internal fun Severity.toMark(): Bitmap {
    val bitmap = createBitmap(MARK_PIXELS, MARK_PIXELS)
    val path = outline(Size(MARK_PIXELS.toFloat(), MARK_PIXELS.toFloat())).asAndroidPath()
    Canvas(bitmap).drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG))
    return bitmap
}
