package org.dr460nf1r3.dragoneye.testing.screens

import android.app.UiModeManager
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

const val PHONE = "w400dp-h860dp-notnight-xhdpi"
const val PHONE_DARK = "w400dp-h860dp-night-xhdpi"

/** In front of the other qualifiers, for example of [PHONE]. */
const val GERMAN = "de-rDE-"
const val WIDE = "w900dp-h800dp-land-notnight-xhdpi"
const val WIDE_DARK = "w900dp-h800dp-land-night-xhdpi"

/** Compares the [content] with the reference image of that name in the module, and checks its touch targets. */
fun picture(
    name: String,
    colors: ThemeColors = imageColors(),
    content: @Composable () -> Unit,
) {
    var problems = emptyList<String>()
    captureRoboImage(filePath = pathOf(name)) {
        CompositionLocalProvider(LocalInspectionMode provides true) {
            DragonEyeTheme(isMotionRemoved = true, colors = colors) {
                Surface(Modifier.onTouchProblems { problems = it }, content = content)
            }
        }
    }
    assertNone(problems)
}

/** The colours of DragonEye with the highest contrast of the system settings. Robolectric has no such wallpaper. */
fun highContrastPicture(
    name: String,
    content: @Composable () -> Unit,
) {
    val settings = RuntimeEnvironment.getApplication().getSystemService(UiModeManager::class.java)
    shadowOf(settings).setContrast(1f)
    picture(name, ThemeColors.BRAND, content)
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
        waitUntil(conditionDescription = "The screen shows: $text", timeoutMillis = LONGEST_WAIT_MILLIS) {
            waitForIdle()
            onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
        onRoot().captureRoboImage(pathOf(name))
        assertTouchTargets()
    }
}

/** Compares all windows with the reference image, so a sheet or a dialog is in it too, and checks the touch targets. */
@OptIn(ExperimentalRoborazziApi::class)
fun ComposeContentTestRule.windowPicture(name: String) {
    waitForIdle()
    captureScreenRoboImage(pathOf(name))
    assertTouchTargets()
}

/** The theme fills the window, so the background of a sheet or a dialog is not the white one of the test activity. */
fun ComposeContentTestRule.windowPicture(
    name: String,
    content: @Composable () -> Unit,
) {
    setContent { Themed { Box(Modifier.fillMaxSize()) { content() } } }
    windowPicture(name)
}

/** Compares the [content] of an image file that the app wrote for another app. */
fun filePicture(
    name: String,
    content: ByteArray,
) {
    BitmapFactory.decodeByteArray(content, 0, content.size).captureRoboImage(pathOf(name))
}

/**
 * The theme without movement, so two images of the same content are equal. It is a preview, because a test does not
 * wait for the thread that calculates a chart. The [haptics] can be [FeltHaptics].
 */
@Composable
fun Themed(
    modifier: Modifier = Modifier,
    haptics: HapticFeedback = LocalHapticFeedback.current,
    colors: ThemeColors = imageColors(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalHapticFeedback provides haptics, LocalInspectionMode provides true) {
        DragonEyeTheme(isMotionRemoved = true, colors = colors) { Surface(modifier, content = content) }
    }
}

fun pathOf(name: String): String = "src/test/screenshots/$name.png"
