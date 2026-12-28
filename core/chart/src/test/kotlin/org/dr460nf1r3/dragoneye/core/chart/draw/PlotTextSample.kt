package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.robolectric.RuntimeEnvironment

/** The text of a drawing in a test, where a dp is a pixel. */
internal fun samplePlotText(): PlotText {
    val density = Density(1f)
    return PlotText(
        TextMeasurer(
            defaultFontFamilyResolver = createFontFamilyResolver(RuntimeEnvironment.getApplication()),
            defaultLocaleList = LocaleList("en"),
            defaultDensity = density,
            defaultLayoutDirection = LayoutDirection.Ltr,
        ),
        TextStyle.Default,
        density,
    )
}
