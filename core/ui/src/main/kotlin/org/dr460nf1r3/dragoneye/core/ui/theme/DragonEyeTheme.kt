package org.dr460nf1r3.dragoneye.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import org.dr460nf1r3.dragoneye.core.ui.time.LocalDeviceClock
import org.dr460nf1r3.dragoneye.core.ui.time.rememberDeviceClock

/**
 * The app theme. The type scale and the shapes are the expressive ones of Material, with the emphasized styles.
 *
 * The times below it follow the time zone and the clock format of the phone.
 *
 * Android already adapts the [ThemeColors.WALLPAPER] colours to the contrast that the user selected.
 */
@Composable
public fun DragonEyeTheme(
    isMotionRemoved: Boolean,
    colors: ThemeColors = ThemeColors.WALLPAPER,
    content: @Composable () -> Unit,
) {
    MaterialExpressiveTheme(
        colorScheme = colors.scheme(isDark = isSystemInDarkTheme()),
        motionScheme = if (isMotionRemoved) MotionScheme.standard() else MotionScheme.expressive(),
    ) {
        CompositionLocalProvider(LocalDeviceClock provides rememberDeviceClock(), content = content)
    }
}

@Composable
@ReadOnlyComposable
private fun ThemeColors.scheme(isDark: Boolean): ColorScheme {
    val context = LocalContext.current
    return when (this) {
        ThemeColors.WALLPAPER -> if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        ThemeColors.BRAND -> if (isDark) BrandDark else BrandLight
    }
}
