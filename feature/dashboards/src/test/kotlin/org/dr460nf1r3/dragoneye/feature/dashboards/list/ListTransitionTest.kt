package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.component.listItem
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.dr460nf1r3.dragoneye.testing.screens.TransitionStage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A starred dashboard is in the list as a card and as a row, and the one that the user taps becomes the screen. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class ListTransitionTest {
    @get:Rule
    val compose = createComposeRule()

    private val stage = TransitionStage(compose)
    private val node = summary(uid = UID, title = "Node", folder = "Linux", isStarred = true)

    // The card says the folder below its title.
    private val card get() = compose.onNode(hasClickAction() and hasText("Node") and hasText("Linux"))
    private val row get() = compose.onNode(hasClickAction() and hasText("Node") and !hasText("Linux"))

    @Before
    fun show() {
        val state = LIST_CONTENT.copy(starred = listOf(node), folders = listOf(DashboardFolder("Linux", listOf(node))))
        stage.show { elements ->
            DashboardListScreen(
                state = state,
                search = rememberTextFieldState(),
                actions = listActions { uid, isRow -> stage.open(DashboardKey(uid, isFromRow = isRow).listItem) },
                sharedElements = elements,
            )
        }
    }

    @Test
    fun `the row of a folder becomes the dashboard`() = stage.assertBecomesDetail(row)

    @Test
    fun `the card becomes the dashboard`() = stage.assertBecomesDetail(card)

    @Test
    fun `back brings the dashboard to its row again`() = stage.assertComesBack(row)
}
