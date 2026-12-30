package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.ThemeContrast
import org.dr460nf1r3.dragoneye.core.ui.theme.BRAND_SCHEMES
import org.dr460nf1r3.dragoneye.core.ui.theme.GRAPHIC
import org.dr460nf1r3.dragoneye.core.ui.theme.TEXT
import org.dr460nf1r3.dragoneye.core.ui.theme.assertContrast
import org.dr460nf1r3.dragoneye.core.ui.theme.contrast
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.math.sqrt

// The distance in Oklab. Two neighbours in a palette of ten clear colours have about 0.1.
private const val CLEARLY_DIFFERENT = 0.1f

// A distance of 0.02 is just visible. A warning also has a shape and an icon, so it needs less than another severity.
private const val DIFFERENT = 0.05f

// Two pale areas have less colour, so their distance is smaller.
private const val DIFFERENT_AREA = 0.02f

@RunWith(RobolectricTestRunner::class)
class SeverityColorTest {
    private val context = RuntimeEnvironment.getApplication()

    private val schemes: Map<String, ColorScheme> =
        BRAND_SCHEMES +
            mapOf(
                "dynamic light" to dynamicLightColorScheme(context),
                "dynamic dark" to dynamicDarkColorScheme(context),
            ) +
            (0 until 360 step 30).flatMap { hue ->
                listOf(
                    "wallpaper $hue light" to lightColorScheme(primary = wallpaper(hue, lightness = 0.35f)),
                    "wallpaper $hue dark" to darkColorScheme(primary = wallpaper(hue, lightness = 0.8f)),
                ) +
                    BRAND_SCHEMES.map { (name, scheme) ->
                        val lightness = if ("dark" in name) 0.85f else 0.25f
                        "$name with wallpaper $hue" to scheme.copy(primary = wallpaper(hue, lightness))
                    }
            }

    @Test
    fun `each mark is visible on its surface and the icon on the mark`() {
        forEachSeverity { name, scheme, severity ->
            val mark = scheme.colorOf(severity)
            assertContrast("$name mark", mark to scheme.surface, minimum = GRAPHIC)
            assertContrast("$name mark on its container", mark to scheme.containerOf(severity).color, GRAPHIC)
            assertContrast("$name icon", scheme.iconColorOn(severity) to mark, minimum = GRAPHIC)
        }
    }

    @Test
    fun `a text on an area with a meaning is readable`() {
        forEachSeverity { name, scheme, severity ->
            val container = scheme.containerOf(severity)
            assertContrast("$name text", container.onColor to container.color, minimum = TEXT)
        }
    }

    @Test
    fun `the contrast of the system makes marks and text stronger`() {
        listOf(
            ThemeContrast.MEDIUM to (TEXT to 7f),
            ThemeContrast.HIGH to (7f to 9f),
        ).forEach { (contrast, minimum) ->
            forEachSeverity { name, scheme, severity ->
                if (scheme.contrast == contrast) {
                    val container = scheme.containerOf(severity)
                    assertContrast("$name mark", scheme.colorOf(severity) to scheme.surface, minimum.first)
                    assertContrast("$name text", container.onColor to container.color, minimum.second)
                }
            }
        }
    }

    @Test
    fun `no two severities look alike in any theme`() {
        schemes.forEach { (name, scheme) ->
            val marks = Severity.entries.associateWith { scheme.colorOf(it) }
            marks.forEach { (first, color) ->
                marks.filterKeys { it > first }.forEach { (second, other) ->
                    val distance = color.distanceTo(other)
                    assertTrue("$name: $first and $second have $distance", distance >= CLEARLY_DIFFERENT)
                }
            }
        }
    }

    @Test
    fun `a warning stays amber with each wallpaper`() {
        schemes.forEach { (name, scheme) ->
            val color = scheme.colorOf(Severity.WARNING)
            val isAmber = color.red > color.green && color.green > color.blue * 1.2f
            assertTrue("$name has the warning $color", isAmber)
        }
    }

    @Test
    fun `a warning does not look like a normal element in the amber of the brand`() {
        BRAND_SCHEMES.forEach { (name, scheme) ->
            val mark = scheme.colorOf(Severity.WARNING).distanceTo(scheme.primary)
            assertTrue("$name: a warning and the main colour have $mark", mark >= DIFFERENT)
            val area = scheme.containerOf(Severity.WARNING).color.distanceTo(scheme.primaryContainer)
            assertTrue("$name: a warning and the main area have $area", area >= DIFFERENT_AREA)
        }
    }

    private fun forEachSeverity(check: (String, ColorScheme, Severity) -> Unit) {
        schemes.forEach { (name, scheme) ->
            Severity.entries.forEach { severity -> check("$name $severity", scheme, severity) }
        }
    }

    private fun Color.distanceTo(other: Color): Float {
        val (l, a, b) = convert(ColorSpaces.Oklab)
        val (otherL, otherA, otherB) = other.convert(ColorSpaces.Oklab)
        return sqrt((l - otherL) * (l - otherL) + (a - otherA) * (a - otherA) + (b - otherB) * (b - otherB))
    }
}

private fun wallpaper(
    hue: Int,
    lightness: Float,
): Color = Color.hsl(hue = hue.toFloat(), saturation = 0.6f, lightness = lightness)
