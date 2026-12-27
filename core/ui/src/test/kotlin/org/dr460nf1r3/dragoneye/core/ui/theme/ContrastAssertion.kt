package org.dr460nf1r3.dragoneye.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue

internal const val TEXT = 4.5f
internal const val GRAPHIC = 3f

internal val BRAND_SCHEMES: Map<String, ColorScheme> =
    ThemeContrast.entries
        .flatMap { contrast ->
            listOf(
                "brand light $contrast" to brandScheme(isDark = false, contrast),
                "brand dark $contrast" to brandScheme(isDark = true, contrast),
            )
        }.toMap()

/** The [colors] are the one in front and the one behind it. */
internal fun assertContrast(
    what: String,
    colors: Pair<Color, Color>,
    minimum: Float,
) {
    val ratio = contrastRatio(colors.first, colors.second)
    assertTrue("$what has a contrast of $ratio", ratio >= minimum)
}
