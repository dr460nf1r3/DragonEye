package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.feature.dashboards.WORKING
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val TOOLBAR = "toolbar"

/** The toolbar floats above the panels, and a tap on a panel opens it. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PHONE)
class DashboardToolbarTest {
    @get:Rule
    val compose = createComposeRule()

    private var opened = 0

    @Test
    fun `a tap between the buttons does not open the panel behind them`() {
        show()

        compose.onNodeWithTag(TOOLBAR).performTouchInput { click(Offset(x = centerX, y = 2.dp.toPx())) }

        assertEquals(0, opened)
    }

    private fun show() =
        compose.setContent {
            Themed {
                Box(Modifier.fillMaxSize().clickable { opened++ }) {}
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    DashboardToolbar(
                        state = WORKING,
                        onOpenTime = {},
                        onAction = {},
                        modifier = Modifier.testTag(TOOLBAR),
                    )
                }
            }
        }
}
