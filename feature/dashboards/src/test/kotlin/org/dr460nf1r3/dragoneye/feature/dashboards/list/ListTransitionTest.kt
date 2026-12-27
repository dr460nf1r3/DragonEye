package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.width
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SharedElements
import org.dr460nf1r3.dragoneye.feature.dashboards.component.listItem
import org.dr460nf1r3.dragoneye.feature.dashboards.component.sharedWith
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

/** A starred dashboard is in the list as a card and as a row, and the one that the user taps becomes the screen. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class ListTransitionTest {
    @get:Rule
    val compose = createComposeRule()

    private val node = summary(uid = UID, title = "Node", folder = "Linux", isStarred = true)
    private val places = mutableListOf<Rect>()
    private var opened by mutableStateOf<DashboardKey?>(null)

    // The card says the folder below its title.
    private val card get() = compose.onNode(hasClickAction() and hasText("Node") and hasText("Linux"))
    private val row get() = compose.onNode(hasClickAction() and hasText("Node") and !hasText("Linux"))

    @Test
    fun `the row of a folder becomes the dashboard`() = assertStartsAt { row }

    @Test
    fun `the card becomes the dashboard`() = assertStartsAt { card }

    @Test
    fun `back brings the dashboard to its row again`() {
        show()
        val place = row.getBoundsInRoot()
        row.performClick()
        compose.waitForIdle()

        places.clear()
        opened = null
        compose.waitForIdle()

        assertTrue("$place in $places", places.last().isAt(place))
    }

    private fun assertStartsAt(item: () -> SemanticsNodeInteraction) {
        show()
        val place = item().getBoundsInRoot()
        item().performClick()
        compose.waitForIdle()

        assertTrue("$place in $places", places.any { it.isAt(place) })
        assertEquals(400f, places.last().width, TOLERANCE)
    }

    // The dashboard keeps its form, and the item cuts off what is above and below it.
    private fun Rect.isAt(item: DpRect): Boolean =
        abs(width - item.width.value) < TOLERANCE &&
            abs(center.x - (item.left + item.right).value / 2) < TOLERANCE &&
            abs(center.y - (item.top + item.bottom).value / 2) < TOLERANCE

    // At this density a pixel is a dp.
    private fun onPlaced(coordinates: LayoutCoordinates) {
        places += coordinates.findRootCoordinates().localBoundingBoxOf(coordinates, clipBounds = false)
    }

    private fun show() {
        val state = LIST_CONTENT.copy(starred = listOf(node), folders = listOf(DashboardFolder("Linux", listOf(node))))
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = false) {
                SharedTransitionLayout {
                    val transition: SharedTransitionScope = this
                    AnimatedContent(opened, transitionSpec = { fadeIn() togetherWith fadeOut() }) { key ->
                        val elements = remember { SharedElements(transition, this) }
                        if (key == null) {
                            val actions = listActions { uid, isRow -> opened = DashboardKey(uid, isFromRow = isRow) }
                            DashboardListScreen(
                                state = state,
                                search = rememberTextFieldState(),
                                actions = actions,
                                sharedElements = elements,
                            )
                        } else {
                            Box(
                                Modifier
                                    .sharedWith(elements, key.listItem)
                                    .fillMaxSize()
                                    .onGloballyPositioned(::onPlaced),
                            )
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private companion object {
        const val TOLERANCE = 2f
    }
}
