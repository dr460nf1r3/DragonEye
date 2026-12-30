package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val TO_END = "toEnd"
private const val TO_START = "toStart"

/** One row in the middle of each swipe. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class SwipeRowScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun light() = swipedRows("SwipeRow_light")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = swipedRows("SwipeRow_dark")

    private fun swipedRows(name: String) {
        compose.setContent {
            Themed {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(16.dp)) {
                    SwipeSample(onSwipe = {}, modifier = Modifier.testTag(TO_END))
                    SwipeSample(onSwipe = {}, modifier = Modifier.testTag(TO_START))
                }
            }
        }
        drag(TO_END, pointer = 0, share = 0.5f)
        drag(TO_START, pointer = 1, share = -0.5f)
        compose.windowPicture(name)
    }

    private fun drag(
        tag: String,
        pointer: Int,
        share: Float,
    ) = compose.onNodeWithTag(tag).performTouchInput {
        down(pointer, center)
        repeat(10) { moveBy(pointer, Offset(x = width * share / 10, y = 0f)) }
    }
}
