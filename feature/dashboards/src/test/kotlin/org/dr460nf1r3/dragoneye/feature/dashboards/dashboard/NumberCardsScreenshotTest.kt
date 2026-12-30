package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.feature.dashboards.BARS_AND_TABLE
import org.dr460nf1r3.dragoneye.feature.dashboards.NUMBERS
import org.dr460nf1r3.dragoneye.feature.dashboards.SMALL_TABLET
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.highContrastPicture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class NumberCardsScreenshotTest {
    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun numbers() = dashboardPicture("Dashboard_numbers", NUMBERS)

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun numbersGermanDark() = dashboardPicture("Dashboard_numbers_german_dark", NUMBERS)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun numbersHighContrast() = highContrastPicture("Dashboard_numbers_high_contrast") { DashboardAtNow(NUMBERS) }

    @Test
    @Config(fontScale = 1.3f)
    fun numbersLargerFont() = dashboardPicture("Dashboard_numbers_larger_font", NUMBERS)

    @Test
    @Config(fontScale = 2f)
    fun numbersLargeFont() = dashboardPicture("Dashboard_numbers_large_font", NUMBERS)

    @Test
    @Config(qualifiers = SMALL_TABLET)
    fun numbersInTwoColumns() = dashboardPicture("Dashboard_numbers_two_columns", NUMBERS)

    @Test
    @Config(qualifiers = "w380dp-h1300dp-notnight-xhdpi")
    fun barsAndTable() = dashboardPicture("Dashboard_bars_and_table", BARS_AND_TABLE)

    @Test
    @Config(qualifiers = "w380dp-h1300dp-notnight-xhdpi", fontScale = 1.5f)
    fun barsAndTableLargeFont() = dashboardPicture("Dashboard_bars_and_table_large_font", BARS_AND_TABLE)
}
