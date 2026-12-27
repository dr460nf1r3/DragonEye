package org.dr460nf1r3.dragoneye.core.ui.theme

import android.app.UiModeManager
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

// Android goes from -1 to 1 and gives 0.5 for the medium and 1 for the high contrast of its settings.
private const val MEDIUM_FROM = 1f / 3
private const val HIGH_FROM = 2f / 3

// Material gives the quiet outline a ratio of about 1.5, 3 and 5 on the strongest container, with each palette.
private const val MEDIUM_OUTLINE = 2.4f
private const val HIGH_OUTLINE = 4.3f

/** The steps of the contrast in the system settings. */
internal enum class ThemeContrast {
    STANDARD,
    MEDIUM,
    HIGH,
    ;

    companion object {
        fun fromSystem(systemValue: Float): ThemeContrast =
            when {
                systemValue >= HIGH_FROM -> HIGH
                systemValue >= MEDIUM_FROM -> MEDIUM
                else -> STANDARD
            }
    }
}

/**
 * The contrast that this scheme was made for. Android gives the colours of the wallpaper without their contrast, and a
 * widget or a drawing only has the scheme.
 */
internal val ColorScheme.contrast: ThemeContrast
    get() {
        val outline = contrastRatio(first = outlineVariant, second = surfaceContainerHighest)
        return when {
            outline >= HIGH_OUTLINE -> ThemeContrast.HIGH
            outline >= MEDIUM_OUTLINE -> ThemeContrast.MEDIUM
            else -> ThemeContrast.STANDARD
        }
    }

/** The contrast of the system settings. Follows a change while the app is open. */
@Composable
internal fun rememberSystemContrast(): ThemeContrast {
    val context = LocalContext.current
    val system = remember(context) { context.getSystemService(UiModeManager::class.java) }
    var contrast by remember(system) { mutableStateOf(ThemeContrast.fromSystem(system.contrast)) }
    DisposableEffect(system) {
        val listener = UiModeManager.ContrastChangeListener { contrast = ThemeContrast.fromSystem(it) }
        system.addContrastChangeListener(context.mainExecutor, listener)
        contrast = ThemeContrast.fromSystem(system.contrast)
        onDispose { system.removeContrastChangeListener(listener) }
    }
    return contrast
}
