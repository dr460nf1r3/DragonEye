package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.assertTouchTargets
import org.dr460nf1r3.dragoneye.testing.screens.isCut
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val BAR = "bar"
private const val SMALLEST = "w320dp-h240dp-notnight-xhdpi"
private val ACTIONS =
    BarActions(
        icons = listOf(action("Filter"), action("Silences")),
        entries = listOf(Menu.Entry("Settings", onClick = {})),
    )

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class AssistantButtonTest {
    @get:Rule
    val compose = createComposeRule()

    private var opened = 0

    @Test
    fun `without an assistant there is no icon`() {
        show(onOpen = null) { Bar() }

        compose.onNodeWithContentDescription("Assistant").assertDoesNotExist()
    }

    @Test
    fun `the icon opens the assistant`() {
        show { Bar() }

        compose.onNodeWithContentDescription("Assistant").assertHasClickAction().performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `the icon is between the other ones and the menu`() {
        show { Bar(ACTIONS) }

        val places = listOf("Silences", "Assistant", "More").map { boundsOf(it).left }
        assertEquals("The order is wrong: $places", places.sorted(), places)
        val bar = compose.onNodeWithTag(BAR).getUnclippedBoundsInRoot()
        assertEquals("the menu ends at the margin", 20f, (bar.right - boundsOf("More").right).value, 1f)
    }

    @Test
    fun `the icon is the last one of a bar without a menu`() {
        show { Bar(BarActions(listOf(action("Filter")))) }

        assertTrue(boundsOf("Assistant").left >= boundsOf("Filter").right)
    }

    @Test
    @Config(qualifiers = GERMAN + SMALLEST, fontScale = 2f)
    fun `with the largest font the icons are in the menu, so the title is complete in the smallest window`() {
        show { Bar(ACTIONS, onBack = {}) }

        assertFalse("The title is cut", compose.isCut("Alerts"))
        val title = compose.onNodeWithText("Alerts").getUnclippedBoundsInRoot()
        assertTrue("The title covers an icon", title.right <= boundsOf("Assistent").left)
        assertEquals("the size of the menu", 40.dp, boundsOf("Mehr").width)
        compose.assertTouchTargets()
        compose.onNodeWithContentDescription("Filter").assertDoesNotExist()
        compose.onNodeWithContentDescription("Silences").assertDoesNotExist()
        compose.onNodeWithContentDescription("Mehr").performClick()
        listOf("Filter", "Silences", "Settings").forEach { compose.onNodeWithText(it).assertExists() }
    }

    @Test
    @Config(qualifiers = SMALLEST)
    fun `with the normal font the same icons are in the bar`() {
        show { Bar(ACTIONS, onBack = {}) }

        listOf("Filter", "Silences", "Assistant", "More").forEach { assertEquals(it, 40.dp, boundsOf(it).width) }
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Filter").assertDoesNotExist()
    }

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h64dp-night-xhdpi")
    fun picture() = picture("TopBar_assistant") { Assisted { Bar(ACTIONS) } }

    @Test
    @Config(qualifiers = "w320dp-h88dp-notnight-xhdpi", fontScale = 2f)
    fun largeFont() = picture("TopBar_assistant_large_font") { Assisted { Bar(ACTIONS, onBack = {}) } }

    private fun boundsOf(description: String): DpRect =
        compose.onNodeWithContentDescription(description).getUnclippedBoundsInRoot()

    private fun show(
        onOpen: (() -> Unit)? = { opened++ },
        content: @Composable () -> Unit,
    ) = compose.setContent {
        DragonEyeTheme(isMotionRemoved = true) { Assisted(onOpen) { Column { content() } } }
    }
}

@Composable
private fun Assisted(
    onOpen: (() -> Unit)? = {},
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalAssistant provides onOpen, content = content)
}

@Composable
private fun Bar(
    actions: BarActions = BarActions(),
    onBack: (() -> Unit)? = null,
) {
    ScreenTopBar(title = "Alerts", modifier = Modifier.testTag(BAR), onBack = onBack, actions = actions)
}

private fun action(label: String) = BarAction.Button(label, R.drawable.ui_settings, onClick = {})
