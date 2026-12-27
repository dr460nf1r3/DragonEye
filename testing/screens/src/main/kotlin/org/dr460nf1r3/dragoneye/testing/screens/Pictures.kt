package org.dr460nf1r3.dragoneye.testing.screens

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme

const val PHONE = "w400dp-h860dp-notnight-xhdpi"
const val PHONE_DARK = "w400dp-h860dp-night-xhdpi"
const val WIDE = "w900dp-h800dp-land-notnight-xhdpi"

/** Compares the [content] with the reference image of that name in the module of the test. */
fun picture(
    name: String,
    content: @Composable () -> Unit,
) {
    captureRoboImage(filePath = pathOf(name)) { Themed(content = content) }
}

/** Waits for the [text], for example of a snackbar, because a [picture] can miss what comes after the first frame. */
@OptIn(ExperimentalTestApi::class)
fun pictureWithText(
    name: String,
    text: String,
    content: @Composable () -> Unit,
) {
    runComposeUiTest {
        setContent { Themed(content = content) }
        waitUntil { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        onRoot().captureRoboImage(pathOf(name))
    }
}

/** Compares all windows with the reference image, so a sheet, a dialog and a menu are in it. */
@OptIn(ExperimentalRoborazziApi::class)
fun ComposeContentTestRule.windowPicture(name: String) {
    waitForIdle()
    captureScreenRoboImage(pathOf(name))
}

fun ComposeContentTestRule.windowPicture(
    name: String,
    content: @Composable () -> Unit,
) {
    setContent { Themed(content = content) }
    windowPicture(name)
}

/** The theme without movement, so two images of the same content are equal. */
@Composable
fun Themed(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    DragonEyeTheme(isMotionRemoved = true) { Surface(modifier, content = content) }
}

fun pathOf(name: String): String = "src/test/screenshots/$name.png"
