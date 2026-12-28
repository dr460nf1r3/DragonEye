package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.robolectric.RuntimeEnvironment

/** A text without a screen, where one dp is one pixel. */
internal fun plotText(): PlotText {
    val density = Density(1f)
    val measurer =
        TextMeasurer(
            defaultFontFamilyResolver = createFontFamilyResolver(RuntimeEnvironment.getApplication()),
            defaultLocaleList = LocaleList("en"),
            defaultDensity = density,
            defaultLayoutDirection = LayoutDirection.Ltr,
        )
    return PlotText(measurer, TextStyle.Default, density)
}
