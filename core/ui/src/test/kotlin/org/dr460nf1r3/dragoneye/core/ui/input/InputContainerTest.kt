package org.dr460nf1r3.dragoneye.core.ui.input

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.ui.choice.SearchField
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceForm
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val FORM = "form"
private const val SEARCH = "search"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class InputContainerTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a field on a screen has the usual container`() =
        assertContainer(ColorScheme::surfaceContainerHigh) { Fields() }

    @Test
    fun `a field on a page in a pane has the usual container`() =
        assertContainer(ColorScheme::surfaceContainerHigh) { ChoiceForm("Filter", onClose = null) { Fields() } }

    @Test
    fun `a field on a page of a sheet has the highest container`() =
        assertContainer(ColorScheme::surfaceContainerHighest) { ChoicePage("Filter", onClose = {}) { Fields() } }

    @Test
    fun `a field in a form of a sheet has the highest container`() =
        assertContainer(ColorScheme::surfaceContainerHighest) { ChoiceForm("Filter", onClose = {}) { Fields() } }

    @Test
    fun `a field on a card has the highest container`() =
        assertContainer(ColorScheme::surfaceContainerHighest) { RaisedInputs { Fields() } }

    @Test
    fun `a field in a dialog has the colour of the screen`() =
        assertContainer(ColorScheme::surface) { DialogInputs { Fields() } }

    private fun assertContainer(
        expected: (ColorScheme) -> Color,
        content: @Composable () -> Unit,
    ) {
        var color = Color.Unspecified
        compose.setContent {
            Themed(colors = ThemeColors.BRAND) {
                color = expected(MaterialTheme.colorScheme)
                content()
            }
        }

        assertEquals(listOf(color, color), listOf(FORM, SEARCH).map(::containerOf))
    }

    // Above the text in the middle, where neither a rounded end nor a label is.
    private fun containerOf(field: String): Color =
        compose
            .onNodeWithTag(field)
            .captureToImage()
            .toPixelMap()
            .run { get(x = width / 2, y = height / 10) }
}

@Composable
private fun Fields() {
    Column {
        InputField(TextFieldState(), "Label", Modifier.testTag(FORM))
        SearchField(TextFieldState(), placeholder = "Search", modifier = Modifier.testTag(SEARCH))
    }
}
