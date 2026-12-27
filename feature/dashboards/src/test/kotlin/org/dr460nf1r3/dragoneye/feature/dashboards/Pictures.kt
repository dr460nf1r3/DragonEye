package org.dr460nf1r3.dragoneye.feature.dashboards

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import com.github.takahirom.roborazzi.captureRoboImage
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme

internal const val PHONE = "w400dp-h860dp-notnight-xhdpi"
internal const val PHONE_DARK = "w400dp-h860dp-night-xhdpi"
internal const val PHONE_ON_ITS_SIDE = "w860dp-h400dp-land-notnight-xhdpi"
internal const val SMALL_TABLET = "w700dp-h900dp-notnight-xhdpi"
internal const val TABLET = "w1200dp-h800dp-land-notnight-xhdpi"

/** Compares the content with the reference image of that name. */
internal fun picture(
    name: String,
    content: @Composable () -> Unit,
) = captureRoboImage(filePath = "src/test/screenshots/$name.png") {
    DragonEyeTheme(isMotionRemoved = true) { Surface(content = content) }
}
