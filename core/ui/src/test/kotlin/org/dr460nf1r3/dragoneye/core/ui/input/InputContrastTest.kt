package org.dr460nf1r3.dragoneye.core.ui.input

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.core.ui.theme.GRAPHIC
import org.dr460nf1r3.dragoneye.core.ui.theme.TEXT
import org.dr460nf1r3.dragoneye.core.ui.theme.allSchemes
import org.dr460nf1r3.dragoneye.core.ui.theme.assertContrast
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

private const val MIN_FILL = 1.1f

@RunWith(RobolectricTestRunner::class)
class InputContrastTest {
    private val schemes = allSchemes(RuntimeEnvironment.getApplication())

    @Test
    fun `the placeholder is readable on each container`() {
        forEachPlace { name, scheme, place ->
            assertContrast(name, scheme.inputPlaceholder() to scheme.inputContainer(place.background), minimum = TEXT)
        }
    }

    @Test
    fun `the container is visible on what is behind it`() {
        forEachPlace { name, scheme, place ->
            assertContrast(name, scheme.inputContainer(place.background) to place.behind(scheme), minimum = MIN_FILL)
        }
    }

    @Test
    fun `the border for the focus and for an error is visible on both of its sides`() {
        forEachPlace { name, scheme, place ->
            val border =
                mapOf(
                    "focus" to scheme.inputBorder(isFocused = true, isError = false),
                    "error" to scheme.inputBorder(isFocused = false, isError = true),
                    "error with the focus" to scheme.inputBorder(isFocused = true, isError = true),
                )
            border.forEach { (state, color) ->
                assertContrast("$name $state", color to scheme.inputContainer(place.background), minimum = GRAPHIC)
                assertContrast("$name $state outside", color to place.behind(scheme), minimum = GRAPHIC)
            }
        }
    }

    private fun forEachPlace(check: (String, ColorScheme, Place) -> Unit) {
        schemes.forEach { (name, scheme) -> Place.entries.forEach { check("$name $it", scheme, it) } }
    }

    private enum class Place(
        val background: InputBackground,
        val behind: (ColorScheme) -> Color,
    ) {
        SCREEN(InputBackground.SCREEN, ColorScheme::surface),
        SHEET(InputBackground.RAISED, ColorScheme::surfaceContainerLow),
        CARD(InputBackground.RAISED, ColorScheme::surfaceContainer),
        DIALOG(InputBackground.DIALOG, ColorScheme::surfaceContainerHigh),
    }
}
