package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.core.ui.theme.BRAND_SCHEMES
import org.dr460nf1r3.dragoneye.core.ui.theme.TEXT
import org.dr460nf1r3.dragoneye.core.ui.theme.assertContrast
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class NoticeButtonTest {
    @get:Rule
    val compose = createComposeRule()

    // The wallpaper has the quietest text, so the colours of the brand alone prove nothing.
    private val schemes =
        RuntimeEnvironment.getApplication().let { context ->
            BRAND_SCHEMES +
                mapOf("dark" to dynamicDarkColorScheme(context), "light" to dynamicLightColorScheme(context))
        }
    private var scheme by mutableStateOf(BRAND_SCHEMES.values.first())
    private var severity by mutableStateOf(Severity.OK)

    @Test
    fun `the button is readable on each area with a meaning`() =
        assertReadable { NoticeButton(text = "Continue", onClick = {}) }

    @Test
    fun `the button with a menu is readable on each area with a meaning`() =
        assertReadable {
            SplitButton(
                text = "Continue",
                onClick = {},
                menu = Menu(),
                menuDescription = "Periods",
                isOnSeverity = true,
            )
        }

    private fun assertReadable(button: @Composable () -> Unit) {
        compose.setContent {
            MaterialTheme(colorScheme = scheme) {
                NoticeCard(severity = severity, title = "Title", explanation = "Text", content = button)
            }
        }

        schemes.forEach { (name, colors) -> Severity.entries.forEach { check(name, colors, it) } }
    }

    private fun check(
        name: String,
        colors: ColorScheme,
        meaning: Severity,
    ) {
        compose.runOnIdle {
            scheme = colors
            severity = meaning
        }
        assertContrast("$name $meaning", textColor() to colors.containerOf(meaning).color, TEXT)
    }

    private fun textColor(): Color {
        val results = mutableListOf<TextLayoutResult>()
        compose
            .onNodeWithText("Continue", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> assertTrue(read(results)) }
        val layout = results.single()
        return layout.layoutInput.style.color
    }
}
