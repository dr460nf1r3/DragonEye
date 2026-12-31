package org.dr460nf1r3.dragoneye.surface.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.LocalAppWidgetOptions
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import org.dr460nf1r3.dragoneye.core.chart.ChartPicture
import org.dr460nf1r3.dragoneye.surface.R
import kotlin.math.sqrt

// Android permits one and a half screens with four bytes for each pixel, for all sizes and both themes together. A half
// of it stays free for the marks and for a phone that has a smaller screen too.
private const val SCREENS = 0.75f

// A widget has at least one size for each orientation.
private const val LEAST_SIZES = 2
private const val THEMES = 2

/** The chart as one picture for each theme, because Glance cannot draw a path. The launcher takes the one it needs. */
@Composable
internal fun ChartImage(
    picture: ChartPicture,
    space: DpSize,
    hasAxes: Boolean,
    isOld: Boolean,
    tone: WidgetTone,
) {
    val context = LocalContext.current
    val sizes = LocalAppWidgetOptions.current.sizeCount()
    val views =
        remember(picture, space, hasAxes, isOld, sizes) {
            val scale = context.imageScale(space, sizes)
            val (day, night) =
                tone.marks.looks(isOld).map { look ->
                    context.draw(picture = picture, space = space, scale = scale, look = look, hasAxes = hasAxes)
                }
            RemoteViews(context.packageName, R.layout.surface_chart).apply {
                setIcon(R.id.surface_chart, "setImageIcon", day, night)
            }
        }
    AndroidRemoteViews(views, GlanceModifier.fillMaxWidth().height(space.height))
}

private fun Context.draw(
    picture: ChartPicture,
    space: DpSize,
    scale: Float,
    look: ChartPicture.Look,
    hasAxes: Boolean,
): Icon {
    val screen = Density(this)
    val density = Density(density = screen.density * scale, fontScale = screen.fontScale)
    val size = with(density) { IntSize(width = space.width.roundToPx(), height = space.height.roundToPx()) }
    val image =
        picture.draw(
            size = size,
            density = density,
            fonts = createFontFamilyResolver(this),
            look = look,
            hasAxes = hasAxes,
        )
    return Icon.createWithBitmap(image.asAndroidBitmap())
}

/** Smaller than 1 if the pictures with all pixels of the screen need more memory than Android permits. */
internal fun Context.imageScale(
    space: DpSize,
    sizes: Int,
): Float {
    val screen = resources.displayMetrics
    val permitted = screen.widthPixels.toFloat() * screen.heightPixels * SCREENS / (sizes * THEMES)
    val wanted = space.width.value * space.height.value * screen.density * screen.density
    return sqrt(permitted / wanted).coerceAtMost(1f)
}

private fun Bundle.sizeCount(): Int =
    getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
        .orEmpty()
        .size
        .coerceAtLeast(LEAST_SIZES)
