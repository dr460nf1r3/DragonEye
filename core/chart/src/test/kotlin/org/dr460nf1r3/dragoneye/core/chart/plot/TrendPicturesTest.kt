package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTouchInput
import org.dr460nf1r3.dragoneye.core.chart.ShownChart
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.TrendContent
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
class TrendPicturesTest {
    @get:Rule
    val compose = createComposeRule()

    private val table = LegendOptions(isVisible = true, isTable = true, listOf(Calculation.Standard.MAX))

    @Test
    @Config(qualifiers = ON_PHONE)
    fun light() = smallPicture("Trend_light", engine())

    @Test
    @Config(qualifiers = ON_PHONE_DARK)
    fun dark() = smallPicture("Trend_dark", engine())

    @Test
    @Config(qualifiers = ON_PHONE, fontScale = 2f)
    fun largeFont() = smallPicture("Trend_large_font", engine())

    @Test
    @Config(qualifiers = IN_GRID)
    fun logarithmicInTheGrid() =
        smallPicture(
            "Trend_grid",
            engine(speed = Axis(scale = Scale.Logarithmic(10)), content = TrendContent(table, "rpm")),
        )

    @Test
    @Config(qualifiers = ON_PHONE)
    fun empty() = smallPicture("Trend_empty", engine(emptyList()))

    @Test
    @Config(qualifiers = GERMAN + ON_PHONE)
    fun problemInGerman() =
        smallPicture("Trend_problem_german", engine(listOf(ENGINE_ROWS, ENGINE_ROWS.copy(refId = "B"))))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun fullScreen() = tapped("Trend_full_screen")

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK, fontScale = 2f)
    fun fullScreenGermanLargeFont() = tapped("Trend_full_screen_german")

    @Test
    @Config(qualifiers = WIDE)
    fun fullScreenWide() = tapped("Trend_full_screen-wide")

    private fun tapped(name: String) {
        val chart = ShownChart(compose, engine())
        chart.node.performTouchInput { click(center) }
        compose.windowPicture(name)
    }
}
