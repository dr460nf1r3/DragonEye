package org.dr460nf1r3.dragoneye.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/** The app theme, with the colours of the wallpaper. */
@Composable
public fun DragonEyeTheme(
    isMotionRemoved: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    MaterialExpressiveTheme(
        colorScheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context),
        motionScheme = if (isMotionRemoved) MotionScheme.standard() else MotionScheme.expressive(),
        content = content,
    )
}
