package org.dr460nf1r3.dragoneye.core.ui.label

import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import org.dr460nf1r3.dragoneye.core.ui.theme.BRAND_SCHEMES
import org.dr460nf1r3.dragoneye.core.ui.theme.TEXT
import org.dr460nf1r3.dragoneye.core.ui.theme.assertContrast
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

// The least difference at which the edge of an area without text is visible. A pill is readable without it.
private const val EDGE = 1.1f

@RunWith(RobolectricTestRunner::class)
class PillContrastTest {
    private val context = RuntimeEnvironment.getApplication()
    private val schemes =
        BRAND_SCHEMES +
            mapOf(
                "wallpaper light" to dynamicLightColorScheme(context),
                "wallpaper dark" to dynamicDarkColorScheme(context),
            )

    @Test
    fun `a grey pill is visible on a screen, a sheet, a card and an expired silence`() {
        schemes.forEach { (name, scheme) ->
            with(scheme) {
                mapOf("surface" to surface, "sheet" to surfaceContainerLow, "card" to surfaceContainer)
                    .forEach { (area, color) ->
                        assertContrast("$name, pill on $area", surfaceContainerHighest to color, EDGE)
                    }
            }
        }
    }

    @Test
    fun `the text of both pills is readable`() {
        schemes.forEach { (name, scheme) ->
            with(scheme) {
                assertContrast("$name, grey pill", onSurface to surfaceContainerHighest, TEXT)
                assertContrast("$name, active pill", onSecondaryContainer to secondaryContainer, TEXT)
            }
        }
    }
}
