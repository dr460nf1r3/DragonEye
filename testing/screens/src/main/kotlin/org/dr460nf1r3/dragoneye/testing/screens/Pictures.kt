package org.dr460nf1r3.dragoneye.testing.screens

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.takahirom.roborazzi.captureRoboImage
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

/** The theme without movement, so two images of the same content are equal. */
@Composable
fun Themed(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    DragonEyeTheme(isMotionRemoved = true) { Surface(modifier, content = content) }
}

fun pathOf(name: String): String = "src/test/screenshots/$name.png"
