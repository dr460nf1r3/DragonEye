package org.dr460nf1r3.dragoneye.feature.assistant.overview

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.InvestigationChoice
import org.dr460nf1r3.dragoneye.feature.assistant.CLOUD
import org.dr460nf1r3.dragoneye.feature.assistant.name
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.WIDE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AssistantScreenScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val on =
        AssistantState.On(
            profile = "Home",
            model = CLOUD.name(),
            access = Access.SUGGEST_CHANGES,
            isPromptEdited = true,
        )

    private val investigating = on.copy(investigation = InvestigationChoice(isOn = true))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("Assistant_dark", on)

    @Test
    @Config(qualifiers = PHONE)
    fun light() =
        screen("Assistant_light", on.copy(access = Access.READ_ONLY, isPromptEdited = false, areChatsKept = false))

    @Test
    @DocumentationImage
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun german() = screen("Assistant_german", on)

    @Test
    @DocumentationImage
    @Config(qualifiers = "w320dp-h2100dp-night-xhdpi", fontScale = 2f)
    fun `large font`() = screen("Assistant_large_font", on)

    @Test
    @DocumentationImage
    @Config(qualifiers = WIDE_DARK)
    fun wide() = screen("Assistant_wide", on)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun `question before a deletion`() = screen("Assistant_delete", on) { compose.press("Delete the connection") }

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun `free queries in german`() = screen("Assistant_free_queries_german", on.copy(access = Access.FREE_QUERIES))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun investigations() = screen("Assistant_investigations", investigating)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun `investigations without notifications`() =
        screen("Assistant_investigations_blocked_german", investigating.copy(areNotificationsOn = false))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun `investigations that only read`() =
        screen("Assistant_investigations_read_only", investigating.copy(access = Access.READ_ONLY))

    @Test
    @Config(qualifiers = "w320dp-h2500dp-night-xhdpi", fontScale = 2f)
    fun `investigations in a large font`() = screen("Assistant_investigations_large_font", investigating)

    private fun screen(
        name: String,
        state: AssistantState,
        act: () -> Unit = {},
    ) {
        compose.setContent { Themed { AssistantScreen(state, AssistantActions()) } }
        act()
        compose.windowPicture(name)
    }
}
