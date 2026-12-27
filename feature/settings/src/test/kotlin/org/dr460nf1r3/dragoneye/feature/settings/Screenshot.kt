package org.dr460nf1r3.dragoneye.feature.settings

import androidx.compose.runtime.Composable
import com.github.takahirom.roborazzi.captureRoboImage
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme

internal const val PHONE = "w400dp-h860dp-notnight-xhdpi"
internal const val PHONE_AT_NIGHT = "w400dp-h860dp-night-xhdpi"

internal fun captureScreen(
    name: String,
    screen: @Composable () -> Unit,
) = captureRoboImage("src/test/screenshots/$name.png") { DragonEyeTheme(isMotionRemoved = true, content = screen) }
