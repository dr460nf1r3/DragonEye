package org.dr460nf1r3.dragoneye

import androidx.compose.runtime.Composable
import com.github.takahirom.roborazzi.captureRoboImage
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme

internal fun captureThemed(
    name: String,
    content: @Composable () -> Unit,
) = captureRoboImage("src/test/screenshots/$name.png") { DragonEyeTheme(isMotionRemoved = true, content = content) }
