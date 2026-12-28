package org.dr460nf1r3.dragoneye.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import org.dr460nf1r3.dragoneye.core.look.ThemeContrast
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.ui.time.LocalDeviceClock
import org.dr460nf1r3.dragoneye.core.ui.time.rememberDeviceClock

/**
 * The app theme. The type scale and the shapes are the expressive ones of Material, with the emphasized styles.
 *
 * The times below it follow the time zone and the clock format of the phone.
 *
 * Android adapts the [ThemeColors.WALLPAPER] colours to the contrast that the user selected, and the app does the same
 * with the [ThemeColors.BRAND] colours.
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
private fun ThemeColors.scheme(isDark: Boolean): ColorScheme {
    val context = LocalContext.current
    return when (this) {
        ThemeColors.WALLPAPER -> if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        ThemeColors.BRAND -> brandScheme(isDark, rememberSystemContrast())
    }
}

internal fun brandScheme(
    isDark: Boolean,
    contrast: ThemeContrast,
): ColorScheme =
    when (contrast) {
        ThemeContrast.STANDARD -> if (isDark) BrandDark else BrandLight
        ThemeContrast.MEDIUM -> if (isDark) BrandDarkMedium else BrandLightMedium
        ThemeContrast.HIGH -> if (isDark) BrandDarkHigh else BrandLightHigh
    }
