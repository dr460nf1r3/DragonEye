package org.dr460nf1r3.dragoneye.core.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.core.look.ThemeContrast
import org.junit.Assert.assertTrue

internal const val TEXT = 4.5f
internal const val GRAPHIC = 3f

internal val BRAND_SCHEMES: Map<String, ColorScheme> =
    buildMap {
        ThemeContrast.entries.forEach { contrast ->
            put("brand light $contrast", brandScheme(isDark = false, contrast))
            put("brand dark $contrast", brandScheme(isDark = true, contrast))
        }
    }

/** Also has the colours that Android makes from the wallpaper. */
internal fun allSchemes(context: Context): Map<String, ColorScheme> =
    BRAND_SCHEMES +
        mapOf(
            "dynamic light" to dynamicLightColorScheme(context),
            "dynamic dark" to dynamicDarkColorScheme(context),
        )

/** The [colors] are the one in front and the one behind it. */
internal fun assertContrast(
    what: String,
    colors: Pair<Color, Color>,
    minimum: Float,
) {
    val ratio = contrastRatio(first = colors.first, second = colors.second)
    assertTrue("$what has a contrast of $ratio", ratio >= minimum)
}
