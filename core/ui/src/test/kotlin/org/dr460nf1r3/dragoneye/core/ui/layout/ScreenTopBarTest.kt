package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

private const val BAR = "bar"
private const val LONG = "Verfügbarkeit aller Datenbankserver im Rechenzentrum"
private val AGE = DataTime(readAt = Instant.EPOCH)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class ScreenTopBarTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the title is on the line of the actions`() {
        show { Bar("Alerts") { Action() } }

        val title = boundsOf("Alerts")
        val action = compose.onNodeWithContentDescription("action").getUnclippedBoundsInRoot()
        assertTrue("The title $title is not next to $action", title.top < action.bottom && title.bottom > action.top)
    }

    @Test
    fun `the title starts where the content does, and the actions end there`() {
        show { Bar("Alerts") { Action() } }

        assertEquals(16f, boundsOf("Alerts").left.value, 1f)
        val screen = compose.onNodeWithTag(BAR).getUnclippedBoundsInRoot()
        val action = compose.onNodeWithContentDescription("action").getUnclippedBoundsInRoot()
        assertEquals(16f + BUTTON_INSET, (screen.right - action.right).value, 1f)
    }

    @Test
    fun `a long title ends before the actions`() = assertTitleEnds()

    @Test
    @Config(qualifiers = GERMAN + PHONE, fontScale = 2f)
    fun `a long title ends before the actions in the largest font`() = assertTitleEnds()

    @Test
    fun `the bar is as high with the age of the data as without it`() = assertOneHeight()

    @Test
    @Config(fontScale = 2f)
    fun `the bar has one height in the largest font`() = assertOneHeight()

    private fun assertTitleEnds() {
        show { Bar(LONG, onBack = {}) { repeat(4) { Action("action $it") } } }

        val title = boundsOf(LONG)
        val action = compose.onNodeWithContentDescription("action 0").getUnclippedBoundsInRoot()
        assertTrue("The title $title covers $action", title.right <= action.left)
        assertTrue("The title $title has no space", title.right > title.left)
    }

    private fun assertOneHeight() {
        var time by mutableStateOf<DataTime?>(null)
        show { Bar("Alerts", time = time) { Action() } }
        val before = compose.onNodeWithTag(BAR).getUnclippedBoundsInRoot().height

        time = AGE
        compose.waitForIdle()

        val after = compose.onNodeWithTag(BAR).getUnclippedBoundsInRoot().height
        assertEquals(before, after)
        assertTrue("The title is cut", boundsOf("Alerts").top >= 0.dp)
    }

    private fun boundsOf(text: String): DpRect = compose.onNodeWithText(text).getUnclippedBoundsInRoot()

    private fun show(content: @Composable () -> Unit) =
        compose.setContent { DragonEyeTheme(isMotionRemoved = true) { Column { content() } } }

    private companion object {
        /** Material reserves 48 dp for a button of 40 dp, and the pill has the larger size. */
        const val BUTTON_INSET = 4f
    }
}

@Composable
private fun Bar(
    title: String,
    time: DataTime? = null,
    onBack: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    ScreenTopBar(
        title = title,
        modifier = Modifier.testTag(BAR),
        scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(),
        time = time,
        onBack = onBack,
        content = content,
    )
}

@Composable
private fun Action(description: String = "action") {
    IconButton(onClick = {}) { Icon(painterResource(R.drawable.ui_more), description) }
}
