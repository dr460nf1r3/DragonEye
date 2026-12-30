package org.dr460nf1r3.dragoneye.core.look

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

private const val GRAPHIC = 3f
private const val TEXT = 4.5f

// The turned colour can be outside of sRGB, which cuts it.
private const val CUT = 1.0

private val Fixed = listOf(Severity.OK, Severity.INFO, Severity.WARNING)
private val Error =
    SeverityColors(mark = Color.Red, onMark = Color.Black, container = Color.DarkGray, onContainer = Color.White)
private val Neutral =
    SeverityColors(mark = Color.Gray, onMark = Color.Black, container = Color.DarkGray, onContainer = Color.White)

/** The test of `core:ui` has the schemes of the phone. The background of a watch is black. */
@RunWith(RobolectricTestRunner::class)
class SeverityPaletteTest {
    @Test
    fun `each colour is visible on the black of a watch`() {
        val wallpapers = (0 until 360 step 30).map { Color.hsl(it.toFloat(), saturation = 0.6f, lightness = 0.8f) }
        val palettes = ThemeContrast.entries.flatMap { contrast -> wallpapers.map { darkPalette(contrast, it) } }

        palettes.forEach { palette ->
            Fixed.forEach { severity ->
                val colors = palette.colorsFor(severity)
                assertContrast("$severity mark", colors.mark to Color.Black, minimum = GRAPHIC)
                assertContrast("$severity mark in its area", colors.mark to colors.container, minimum = GRAPHIC)
                assertContrast("$severity icon", colors.onMark to colors.mark, minimum = GRAPHIC)
                assertContrast("$severity text", colors.onContainer to colors.container, minimum = TEXT)
            }
        }
    }

    @Test
    fun `only the contrast of the system replaces the red of the scheme`() {
        val marks = ThemeContrast.entries.map { darkPalette(it).colorsFor(Severity.CRITICAL).mark }

        assertEquals(listOf(Color.Red, ContrastTones.Red.darkMedium.mark, ContrastTones.Red.darkHigh.mark), marks)
        assertEquals(Neutral, darkPalette(ThemeContrast.HIGH).colorsFor(Severity.NEUTRAL))
    }

    @Test
    fun `a colour turns towards the wallpaper by at most 15 degrees and keeps its lightness`() {
        val amber = Color(red = 0.7f, green = 0.45f, blue = 0f)

        assertEquals(amber.lightness(), amber.harmonizedWith(Color.Blue).lightness(), 0.01f)
        assertEquals(0.0, amber.turnTo(amber.harmonizedWith(amber)), 0.5)
        assertEquals(15.0, amber.turnTo(amber.harmonizedWith(Color.Green)), CUT)
        assertEquals(-15.0, amber.turnTo(amber.harmonizedWith(Color.Magenta)), CUT)
    }

    @Test
    fun `a colour turns away from the main colour until 18 degrees are between them`() {
        val amber = Color(red = 0.6f, green = 0.5f, blue = 0.3f)
        val orange = Color(red = 0.6f, green = 0.45f, blue = 0.3f)
        val yellow = Color(red = 0.6f, green = 0.52f, blue = 0.3f)

        listOf(amber, orange, yellow).forEach { anchor ->
            assertEquals(18.0, abs(anchor.turnTo(amber.keptApartFrom(anchor))), CUT)
        }
        assertEquals(0.0, amber.turnTo(amber.keptApartFrom(Color.Blue)), 0.5)
        assertEquals(amber.lightness(), amber.keptApartFrom(orange).lightness(), 0.01f)
    }

    private fun darkPalette(
        contrast: ThemeContrast,
        anchor: Color = Color.White,
    ) = SeverityPalette(
        isLight = false,
        contrast = contrast,
        anchor = anchor,
        area = anchor,
        error = Error,
        neutral = Neutral,
    )

    private fun assertContrast(
        what: String,
        colors: Pair<Color, Color>,
        minimum: Float,
    ) {
        val (darker, lighter) = colors.toList().map { it.luminance() }.sorted()
        val ratio = (lighter + 0.05f) / (darker + 0.05f)
        assertTrue("$what has a contrast of $ratio", ratio >= minimum)
    }

    private fun Color.lightness(): Float = convert(ColorSpaces.Oklab).component1()

    private fun Color.turnTo(other: Color): Double {
        val turn = other.hue() - hue()
        return if (abs(turn) > 180) turn - 360 * (turn / abs(turn)) else turn
    }

    private fun Color.hue(): Double {
        val (_, a, b) = convert(ColorSpaces.Oklab)
        return atan2(y = b.toDouble(), x = a.toDouble()) * 180 / PI
    }
}
