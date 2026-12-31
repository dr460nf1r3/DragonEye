package org.dr460nf1r3.dragoneye.surface.widget

import android.graphics.drawable.BitmapDrawable
import android.view.View
import android.widget.ImageView
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.surface.StoredChart
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.readBefore
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

// One screen and a half with four bytes for each pixel, as `AppWidgetServiceImpl` of Android calculates it.
private const val BYTES = 6

// A foldable phone gives a size for each orientation of both screens.
private val LARGEST_SIZES =
    listOf(
        DpSize(width = 349.dp, height = 455.dp),
        DpSize(width = 697.dp, height = 250.dp),
        DpSize(width = 600.dp, height = 600.dp),
        DpSize(width = 780.dp, height = 480.dp),
    )

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = SurfaceApplication::class, qualifiers = PHONE)
class ChartWidgetTest {
    @Test
    fun `the pictures for all sizes and both themes together are below the limit of Android`() {
        val views = chartWidget(readBefore(MANY_LINES.toStored()), LARGEST_SIZES).views()
        val day = LARGEST_SIZES.map { views.arrange(it).pictureBytes() }
        RuntimeEnvironment.setQualifiers("+night")
        val night = LARGEST_SIZES.map { views.arrange(it).pictureBytes() }

        val screen = application.resources.displayMetrics.run { widthPixels * heightPixels }
        assertTrue("$day and $night bytes", (day + night).all { it > screen / 4 })
        assertTrue("$day and $night bytes for $screen pixels", (day + night).sum() < screen * BYTES)
    }

    @Test
    fun `a widget of the usual size has all pixels of the screen`() {
        val size = DpSize(width = 300.dp, height = 200.dp)
        assertEquals(1f, application.imageScale(size, sizes = 2))
        assertTrue(application.imageScale(size, sizes = 40) < 1)
    }

    @Test
    fun `the launcher changes between the light and the dark chart by itself`() {
        val views = chartWidget(readBefore(ONE_LINE.toStored()), listOf(LARGE)).views()
        val day = views.arrange(LARGE).chartColors()
        RuntimeEnvironment.setQualifiers("+night")
        val night = views.arrange(LARGE).chartColors()

        assertTrue("$day", day.isNotEmpty() && night.isNotEmpty() && day != night)
    }

    /** A colour could look like the state of the stack now. */
    @Test
    fun `an old chart is grey`() {
        val old = readBefore(THREE_LINES.toStored(), Duration.ofHours(1))
        val colors = chartWidget(old, listOf(LARGE)).views().arrange(LARGE).chartColors()

        assertTrue(colors.isNotEmpty())
        assertTrue("$colors", colors.all { color -> color.max() - color.min() <= 2 })
    }

    @Test
    fun `TalkBack reads the title, the last values and their time`() {
        val expected = "CPU load, web-1 42%, web-2 91%, database-primary 63%, At 2:05\u202FPM"
        assertEquals(expected, description(THREE_LINES.toStored()))
        assertTrue(description(MANY_LINES.toStored()).contains("node-exporter-7 54%, 4 more, At"))
    }

    @Test
    fun `the app lock leaves no picture and no value`() {
        application.graph.lock.enabled.value = true
        val view = chartWidget(readBefore(THREE_LINES.toStored()), listOf(LARGE)).views().arrange(LARGE)

        assertEquals(listOf(application.getString(R.string.surface_locked)), view.shownTexts())
        assertFalse(view.descendants().any { it.id == R.id.surface_chart })
    }

    @Test
    fun `a chart of another version waits for the next refresh`() {
        assertTrue(description(StoredChart("{}")).endsWith(application.getString(R.string.surface_waiting)))
    }

    private fun description(chart: StoredChart): String =
        chartWidget(readBefore(chart), listOf(LARGE))
            .views()
            .arrange(LARGE)
            .descendants()
            .mapNotNull { it.contentDescription }
            .single()
            .toString()

    private fun View.images() = descendants().filterIsInstance<ImageView>()

    private fun View.pictureBytes(): Int =
        images().mapNotNull { it.drawable as? BitmapDrawable }.sumOf { it.bitmap.allocationByteCount }

    private fun View.chartColors(): Set<List<Int>> {
        val image = images().single { it.id == R.id.surface_chart }.drawable as BitmapDrawable
        val pixels = image.bitmap.asImageBitmap().toPixelMap()
        return pixels.buffer
            .filter { it ushr 24 == 0xFF }
            .map { listOf(it shr 16 and 0xFF, it shr 8 and 0xFF, it and 0xFF) }
            .toSet()
    }
}
