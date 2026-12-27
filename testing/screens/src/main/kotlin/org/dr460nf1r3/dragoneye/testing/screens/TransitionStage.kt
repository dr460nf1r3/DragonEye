package org.dr460nf1r3.dragoneye.testing.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.width
import org.dr460nf1r3.dragoneye.core.ui.navigation.SharedElements
import org.dr460nf1r3.dragoneye.core.ui.navigation.sharedWith
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import kotlin.math.abs

private const val TOLERANCE = 2f

/** A list whose items become a detail, at a density where a pixel is a dp. */
class TransitionStage(
    private val compose: ComposeContentTestRule,
) {
    private val places = mutableListOf<Rect>()
    private var opened by mutableStateOf<Any?>(null)

    /** The [list] calls [open] for its item. */
    fun show(list: @Composable (SharedElements) -> Unit) {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = false) {
                SharedTransitionLayout {
                    val transition: SharedTransitionScope = this
                    AnimatedContent(opened, transitionSpec = { fadeIn() togetherWith fadeOut() }) { key ->
                        val elements = remember { SharedElements(transition, this) }
                        if (key == null) list(elements) else Detail(elements, key)
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    /** The [key] is the one that the item and its detail share. */
    fun open(key: Any) {
        opened = key
    }

    fun assertBecomesDetail(item: SemanticsNodeInteraction) {
        val place = item.getBoundsInRoot()
        item.performClick()
        compose.waitForIdle()

        check(places.any { it.isAt(place) }) { "The detail does not start at $place. Its places are $places" }
        check(abs(places.last().width - compose.rootWidth) < TOLERANCE) { "The detail ends as ${places.last()}" }
    }

    fun assertComesBack(item: SemanticsNodeInteraction) {
        val place = item.getBoundsInRoot()
        item.performClick()
        compose.waitForIdle()

        places.clear()
        opened = null
        compose.waitForIdle()

        check(places.last().isAt(place)) { "The detail goes to ${places.last()} and not to $place" }
    }

    @Composable
    private fun Detail(
        elements: SharedElements,
        key: Any,
    ) {
        Box(Modifier.sharedWith(elements, key).fillMaxSize().onGloballyPositioned(::onPlaced))
    }

    private fun onPlaced(coordinates: LayoutCoordinates) {
        places += coordinates.findRootCoordinates().localBoundingBoxOf(coordinates, clipBounds = false)
    }

    // The detail keeps its form, and the item cuts off what is above and below it.
    private fun Rect.isAt(item: DpRect): Boolean =
        abs(width - item.width.value) < TOLERANCE &&
            abs(center.x - (item.left + item.right).value / 2) < TOLERANCE &&
            abs(center.y - (item.top + item.bottom).value / 2) < TOLERANCE
}

private val ComposeContentTestRule.rootWidth: Float
    get() =
        onRoot()
            .fetchSemanticsNode()
            .size
            .width
            .toFloat()
