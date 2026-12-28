package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.surface.ReadProblem
import org.dr460nf1r3.dragoneye.core.surface.Reading
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.readBefore
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val SMALLEST_STAT = DpSize(width = 180.dp, height = 48.dp)
private val SMALLEST_ALERTS = DpSize(width = 110.dp, height = 48.dp)

// The smallest number of cells on a phone, then the size of a new widget. A low card is two cells high in landscape.
private val STAT_CELLS = DpSize(width = 203.dp, height = 102.dp)
private val ALERT_CELLS = DpSize(width = 130.dp, height = 102.dp)
private val NEW = DpSize(width = 203.dp, height = 220.dp)
private val LOW = DpSize(width = 180.dp, height = 110.dp)
private val WIDE = DpSize(width = 250.dp, height = 170.dp)

// The metadata has no largest size, so this is a whole home screen of a phone.
private val LARGEST = DpSize(width = 349.dp, height = 455.dp)

private val SIGNED_OUT = Reading<Nothing>(last = null, problem = ReadProblem.SIGNED_OUT)

/** A new size gets an image here if it is a limit of the metadata or of a layout. `WidgetSizeTest` has all of them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = SurfaceApplication::class, qualifiers = PHONE)
class WidgetSizeScreenshotTest {
    @Test
    fun small() {
        statPicture("Size_stat_smallest", readBefore(SINGLE), SMALLEST_STAT)
        statPicture("Size_stat_low", readBefore(SINGLE), LOW)
        statPicture("Size_stat_wide", readBefore(SEVERAL), WIDE)
        alertPicture("Size_alerts_smallest", readBefore(FIRING), SMALLEST_ALERTS)
        alertPicture("Size_alerts_low", readBefore(FIRING), LOW)
        alertPicture("Size_alerts_wide", readBefore(FIRING), WIDE)
    }

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() {
        statPicture("Size_stat_smallest_german", unreachable(GERMAN_VALUES), SMALLEST_STAT)
        statPicture("Size_stat_cells_german", unreachable(GERMAN_VALUES), STAT_CELLS)
        statPicture("Size_stat_low_german", unreachable(LONG_VALUE), LOW)
        statPicture("Size_stat_wide_german", unreachable(GERMAN_VALUES), WIDE)
        alertPicture("Size_alerts_cells_german", unreachable(FIRING), ALERT_CELLS)
        alertPicture("Size_alerts_low_german", unreachable(FIRING), LOW)
    }

    @Test
    @Config(fontScale = 2f)
    fun largestFont() {
        statPicture("Size_stat_smallest_font", readBefore(SINGLE), SMALLEST_STAT)
        statPicture("Size_stat_low_font", readBefore(SINGLE), LOW)
        statPicture("Size_stat_new_font", readBefore(SEVERAL), NEW)
        alertPicture("Size_alerts_smallest_font", readBefore(FIRING), SMALLEST_ALERTS)
        alertPicture("Size_alerts_low_font", readBefore(FIRING), LOW)
        alertPicture("Size_alerts_new_font", readBefore(FIRING), NEW)
        alertPicture("Size_alerts_largest_font", readBefore(FIRING), LARGEST)
    }

    @Test
    @Config(qualifiers = GERMAN + PHONE, fontScale = 2f)
    fun largestGermanFont() {
        statPicture("Size_stat_smallest_german_font", unreachable(LONG_VALUE), SMALLEST_STAT)
        statPicture("Size_stat_low_german_font", unreachable(LONG_VALUE), LOW)
        statPicture("Size_stat_wide_german_font", unreachable(GERMAN_VALUES), WIDE)
        statPicture("Size_stat_largest_german_font", unreachable(GERMAN_VALUES), LARGEST)
        statPicture("Size_stat_empty_german_font", unreachable(GERMAN_VALUES.copy(values = emptyList())), LOW)
        statPicture("Size_stat_signedOut_german_font", SIGNED_OUT, SMALLEST_STAT)
        alertPicture("Size_alerts_signedOut_german_font", SIGNED_OUT, SMALLEST_ALERTS)
        alertPicture("Size_alerts_smallest_german_font", unreachable(FIRING), SMALLEST_ALERTS)
        alertPicture("Size_alerts_low_german_font", unreachable(FIRING), LOW)
        alertPicture("Size_alerts_wide_german_font", unreachable(FIRING), WIDE)
    }

    @Test
    @Config(qualifiers = GERMAN + PHONE, fontScale = 2f)
    fun marksOfReasons() {
        addWidget(AlertWidgetReceiver::class)
        val views = SurfaceContent.Reason.entries.map { ReasonWidget(AlertWidget(), it).views() }
        showAll(views, SMALLEST_ALERTS).capture("Size_alerts_reasons_german_font")
    }
}
