package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTouchInput
import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.chart.ShownChart
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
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
class CandlestickPicturesTest {
    @get:Rule
    val compose = createComposeRule()

    private val content = CandlestickContent(SAMPLE_LEGEND)

    @Test
    @Config(qualifiers = ON_PHONE)
    fun light() = smallPicture("Candlestick_light", prices())

    @Test
    @Config(qualifiers = ON_PHONE_DARK)
    fun dark() = smallPicture("Candlestick_dark", prices())

    @Test
    @Config(qualifiers = ON_PHONE, fontScale = 2f)
    fun largeFont() = smallPicture("Candlestick_large_font", prices())

    @Test
    @Config(qualifiers = IN_GRID)
    fun barsWithAnotherFieldInTheGrid() =
        smallPicture(
            "Candlestick_grid",
            prices(content = content.copy(isBars = true, isShowingAllFields = true)),
        )

    @Test
    @Config(qualifiers = ON_PHONE)
    fun volume() = smallPicture("Candlestick_volume", prices(content = content.copy(hasPrice = false)))

    @Test
    @Config(qualifiers = ON_PHONE)
    fun narrow() = smallPicture("Candlestick_narrow", prices(listOf(priceRows(count = 120))))

    @Test
    @Config(qualifiers = ON_PHONE)
    fun empty() = smallPicture("Candlestick_empty", prices(emptyList()))

    @Test
    @Config(qualifiers = GERMAN + ON_PHONE)
    fun withoutTimesInGerman() = smallPicture("Candlestick_problem_german", prices(listOf(ENGINE_ROWS)))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun fullScreen() = tapped("Candlestick_full_screen", prices())

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK, fontScale = 2f)
    fun fullScreenGermanLargeFont() = tapped("Candlestick_full_screen_german", prices())

    @Test
    @Config(qualifiers = WIDE)
    fun fullScreenWide() = tapped("Candlestick_full_screen-wide", prices())

    private fun tapped(
        name: String,
        scene: PanelScene,
    ) {
        ShownChart(compose, scene).node.performTouchInput { click(center) }
        compose.windowPicture(name)
    }
}
