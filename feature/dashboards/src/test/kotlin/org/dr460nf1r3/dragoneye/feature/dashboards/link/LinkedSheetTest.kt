package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val TITLE = "Hosts"
private val DISKS =
    DashboardSummary(uid = "disks", title = "Disks", folder = null, tags = emptyList(), isStarred = false)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class LinkedSheetTest {
    @get:Rule
    val compose = createComposeRule()
    private var linked by mutableStateOf<LinkedDashboards>(LinkedDashboards.Loading(TITLE))
    private var closed = 0

    @Test
    fun `the sheet does not shrink when a dashboard arrives`() = assertGrows(found(DISKS))

    @Test
    fun `the sheet does not shrink when no dashboard fits`() = assertGrows(found())

    @Test
    fun `the sheet does not shrink when the search fails`() =
        assertGrows(LinkedDashboards.Failed(TITLE, StackError.Unreachable))

    @Test
    fun `the button closes the sheet`() {
        show()

        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()

        assertEquals(1, closed)
    }

    // The sheet ends at the bottom of the window, so a title that moves up is a sheet that grows.
    private fun assertGrows(answer: LinkedDashboards) {
        show()
        val loading = titleTop()

        linked = answer
        compose.waitForIdle()

        val loaded = titleTop()
        assertTrue("The sheet starts at $loading and shrinks to $loaded", loaded <= loading)
    }

    private fun titleTop() = compose.onNodeWithText(TITLE).getUnclippedBoundsInRoot().top

    private fun found(vararg dashboards: DashboardSummary) =
        LinkedDashboards.Found(TITLE, dashboards.toList(), DashboardStart())

    private fun show() {
        compose.setContent { Themed { LinkedSheet(linked, onOpen = {}, onDismiss = { closed++ }) } }
        compose.waitForIdle()
    }
}
