package org.dr460nf1r3.dragoneye.wear.app.look

import android.app.UiModeManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.SeverityColors
import org.dr460nf1r3.dragoneye.core.look.SeverityPalette
import org.dr460nf1r3.dragoneye.core.look.ThemeContrast

@Composable
internal fun severityColors(severity: Severity): SeverityColors {
    val scheme = MaterialTheme.colorScheme
    val contrast = rememberContrast()
    return remember(scheme, contrast, severity) { scheme.toPalette(contrast).colorsFor(severity) }
}

// The settings of the contrast are another activity, so the user comes back from them.
@Composable
private fun rememberContrast(): ThemeContrast {
    val context = LocalContext.current
    val system = remember(context) { context.getSystemService(UiModeManager::class.java) }
    var contrast by remember(system) { mutableFloatStateOf(system.contrast) }
    LifecycleResumeEffect(system) {
        contrast = system.contrast
        onPauseOrDispose {}
    }
    return ThemeContrast.fromSystem(contrast)
}

private fun ColorScheme.toPalette(contrast: ThemeContrast) =
    SeverityPalette(
        isLight = false,
        contrast = contrast,
        anchor = primary,
        area = primaryContainer,
        neutral =
            SeverityColors(
                mark = outline,
                onMark = background,
                container = surfaceContainerHigh,
                onContainer = onSurface,
            ),
        error =
            SeverityColors(
                mark = error,
                onMark = onError,
                container = errorContainer,
                onContainer = onErrorContainer,
            ),
    )
