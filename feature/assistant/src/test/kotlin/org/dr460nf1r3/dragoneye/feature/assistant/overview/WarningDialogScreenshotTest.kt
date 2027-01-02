package org.dr460nf1r3.dragoneye.feature.assistant.overview

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.feature.assistant.CLOUD
import org.dr460nf1r3.dragoneye.feature.assistant.name
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The warnings over the page of the assistant, after the touch that opens them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WarningDialogScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun `warning before free queries`() = freeQueries("Assistant_free_queries")

    @Test
    @Config(qualifiers = "w320dp-h1200dp-night-xhdpi", fontScale = 2f)
    fun `warning before free queries in a large font`() = freeQueries("Assistant_free_queries_large_font")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun `warning before investigations`() =
        warning(name = "Assistant_investigations_warning", choice = "Investigate new alerts")

    @Test
    @Config(qualifiers = GERMAN + "w320dp-h1200dp-night-xhdpi", fontScale = 2f)
    fun `warning before investigations in a large font`() =
        warning(name = "Assistant_investigations_warning_large_font", choice = "Neue Alerts untersuchen")

    private fun freeQueries(name: String) = warning(name, "Free queries")

    private fun warning(
        name: String,
        choice: String,
    ) {
        val state =
            AssistantState
                .On(profile = "Home", model = CLOUD.name(), access = Access.SUGGEST_CHANGES, isPromptEdited = true)
        compose.setContent { Themed { AssistantScreen(state, AssistantActions()) } }
        compose.press(choice)
        compose.windowPicture(name)
    }
}
