package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val BAR = "bar"
private const val SMALLEST = "w320dp-h240dp-notnight-xhdpi"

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
        show { Bar { Actions() } }

        val places = listOf("Silences", "Assistant", "More").map { boundsOf(it).left }
        assertEquals("The order is wrong: $places", places.sorted(), places)
        val bar = compose.onNodeWithTag(BAR).getUnclippedBoundsInRoot()
        assertEquals("the menu ends at the margin", 20f, (bar.right - boundsOf("More").right).value, 1f)
    }

    @Test
    fun `the icon is the last one of a bar without a menu`() {
        show { Bar { Action("Filter") } }

        assertTrue(boundsOf("Assistant").left >= boundsOf("Filter").right)
    }

    @Test
    @Config(qualifiers = GERMAN + SMALLEST, fontScale = 2f)
    fun `all icons keep their size in the smallest window with the largest font`() {
        show { Bar(onBack = {}) { Actions() } }

        val bar = compose.onNodeWithTag(BAR).getUnclippedBoundsInRoot()
        listOf("Filter", "Silences", "Assistent", "Mehr").forEach { name ->
            val icon = boundsOf(name)
            assertEquals("the size of $name", 40.dp, icon.width)
            assertTrue("$name is not in the bar", icon.left >= bar.left && icon.right <= bar.right)
        }
        val title = compose.onNodeWithText("Alerts").getUnclippedBoundsInRoot()
        assertTrue("The title covers an icon", title.right <= boundsOf("Filter").left)
        compose.assertTouchTargets()
    }

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h64dp-night-xhdpi")
    fun picture() = picture("TopBar_assistant") { Assisted { Bar { Actions() } } }

    @Test
    @Config(qualifiers = "w320dp-h88dp-notnight-xhdpi", fontScale = 2f)
    fun largeFont() = picture("TopBar_assistant_large_font") { Assisted { Bar(onBack = {}) { Actions() } } }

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
    onBack: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit = {},
) {
    ScreenTopBar(title = "Alerts", modifier = Modifier.testTag(BAR), onBack = onBack) { content() }
}

@Composable
private fun RowScope.Actions() {
    Action("Filter")
    Action("Silences")
    OverflowMenu(Menu(listOf(Menu.Entry("Settings", onClick = {}))))
}

@Composable
private fun Action(description: String) {
    IconButton(onClick = {}) { Icon(painterResource(R.drawable.ui_settings), description) }
}
