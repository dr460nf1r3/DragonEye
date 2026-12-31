package org.dr460nf1r3.dragoneye.feature.logs.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.feature.logs.LogsEnvironment
import org.dr460nf1r3.dragoneye.feature.logs.NODE
import org.dr460nf1r3.dragoneye.feature.logs.lineBefore
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsKey
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsLinks
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class SurroundingLinkTest {
    @get:Rule
    val compose = createComposeRule()

    private var place by mutableStateOf<LinePlace?>(null)

    @Test
    fun `a line leads to the lines around it, and back leads to the same place in the list`() {
        show(LogSearch(NODE, source = "other-loki"))
        val line = compose.onNodeWithText("line 40", substring = true)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("line 40", substring = true))
        val before = line.getUnclippedBoundsInRoot()
        line.performClick()

        compose.onNodeWithText("Show surrounding lines").performClick()
        compose.waitForIdle()
        assertEquals(LinePlace("other-loki", lineBefore(minutes = 40)), place)
        line.assertDoesNotExist()

        place = null
        compose.waitForIdle()
        assertEquals(before, line.getUnclippedBoundsInRoot())
        compose.onNodeWithText("Copy the line").assertDoesNotExist()
    }

    // The other screen is above this one as in the navigation, which saves the state and keeps the view model.
    private fun show(link: LogSearch) {
        val viewModel = LogsEnvironment(lines = 50).open(link)
        compose.setContent {
            val screens = rememberSaveableStateHolder()
            if (place == null) {
                screens.SaveableStateProvider("logs") {
                    Themed {
                        LogsRoute(
                            key = LogsKey(link),
                            onBack = {},
                            links = LogsLinks(onShowSurrounding = { place = it }),
                            isSignedOut = false,
                            viewModel = viewModel,
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
    }
}
