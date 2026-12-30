package org.dr460nf1r3.dragoneye.core.ui.input

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceForm
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val FOCUSED = "focused"
private const val HIGH_PHONE = "w400dp-h1000dp-notnight-xhdpi"
private val margin = Modifier.padding(16.dp)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class InputScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun light() = picture("Inputs_light") { FormSample(margin, focusedModifier = it) }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = picture("Inputs_dark", ThemeColors.BRAND) { FormSample(margin, focusedModifier = it) }

    @Test
    @Config(qualifiers = HIGH_PHONE, fontScale = 2f)
    fun largeFont() = picture("Inputs_large_font") { FormSample(margin, focusedModifier = it) }

    @Test
    fun search() = picture("Inputs_search_light") { SearchSample(margin, focusedModifier = it) }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun searchDark() = picture("Inputs_search_dark", ThemeColors.BRAND) { SearchSample(margin, focusedModifier = it) }

    @Test
    @Config(qualifiers = PHONE_DARK, fontScale = 2f)
    fun searchLargeFont() =
        picture("Inputs_search_large_font", ThemeColors.BRAND) { SearchSample(margin, focusedModifier = it) }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun sheet() =
        picture("Inputs_sheet_dark", ThemeColors.BRAND) { focused ->
            ChoiceForm("Filter alerts", onClose = {}) {
                SearchSample(focusedModifier = focused)
                InputField(TextFieldState("severity="), "Label filter", problem = PROBLEM)
            }
        }

    private fun picture(
        name: String,
        colors: ThemeColors = ThemeColors.WALLPAPER,
        content: @Composable (focused: Modifier) -> Unit,
    ) {
        compose.setContent { Themed(Modifier.fillMaxSize(), colors = colors) { content(Modifier.testTag(FOCUSED)) } }
        compose.onNodeWithTag(FOCUSED).requestFocus()
        compose.windowPicture(name)
    }
}
