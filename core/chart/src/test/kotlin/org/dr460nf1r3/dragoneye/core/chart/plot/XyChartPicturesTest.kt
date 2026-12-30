package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.chart.ShownChart
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.awaitCalculation
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class XyChartPicturesTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = ON_PHONE)
    fun light() = smallPicture("Xy_light", rooms())

    @Test
    @Config(qualifiers = ON_PHONE_DARK)
    fun dark() = smallPicture("Xy_dark", rooms())

    @Test
    @Config(qualifiers = ON_PHONE, fontScale = 2f)
    fun largeFont() = smallPicture("Xy_large_font", rooms())

    @Test
    @Config(qualifiers = IN_GRID)
    fun twoSeriesInTheGrid() = smallPicture("Xy_grid", twoSeries())

    @Test
    @Config(qualifiers = GERMAN + ON_PHONE)
    fun emptyInGerman() = smallPicture("Xy_empty_german", rooms(emptyList()))

    @Test
    fun tooManyPoints() {
        ShownChart(compose, manyPoints(30_000))
        compose.awaitCalculation()
        compose.windowPicture("Xy_limit")
    }

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun fullScreen() = tapped("Xy_full_screen", rooms())

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK, fontScale = 2f)
    fun fullScreenGermanLargeFont() = tapped("Xy_full_screen_german", rooms(), next = "Nächster Wert")

    @Test
    @Config(qualifiers = WIDE)
    fun fullScreenWide() = tapped("Xy_full_screen-wide", rooms())

    private fun tapped(
        name: String,
        scene: PanelScene,
        next: String = "Next value",
    ) {
        val chart = ShownChart(compose, scene)
        repeat(12) { chart.perform(next) }
        compose.windowPicture(name)
    }
}
