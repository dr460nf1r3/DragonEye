package org.dr460nf1r3.dragoneye.surface.widget

import android.widget.ImageView
import android.widget.TextView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.SizeMode
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.surface.ReadProblem
import org.dr460nf1r3.dragoneye.core.surface.Reading
import org.dr460nf1r3.dragoneye.core.surface.StatValues
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.core.surface.choose
import org.dr460nf1r3.dragoneye.surface.HOME
import org.dr460nf1r3.dragoneye.surface.HOME_CPU
import org.dr460nf1r3.dragoneye.surface.NOW
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.readBefore
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// The smallest sizes of the metadata, each step of the layouts, and the cells of a phone in both orientations.
private val SIZES =
    listOf(
        110 to 48,
        110 to 56,
        110 to 64,
        110 to 96,
        130 to 102,
        110 to 455,
        180 to 48,
        412 to 51,
        180 to 64,
        203 to 102,
        180 to 110,
        412 to 117,
        180 to 130,
        180 to 170,
        203 to 220,
        250 to 170,
        250 to 200,
        180 to 220,
        250 to 300,
        349 to 455,
        697 to 250,
    ).map { (width, height) -> DpSize(width = width.dp, height = height.dp) }

private val MISSING = ReadProblem.entries.map { Reading<Nothing>(last = null, problem = it) }

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = SurfaceApplication::class, qualifiers = PHONE)
class WidgetSizeTest {
    @Test
    fun `no size cuts a text`() = assertNothingCut()

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun `no size cuts a German text`() = assertNothingCut()

    @Test
    @Config(fontScale = 2f)
    fun `no size cuts a text of the largest font`() = assertNothingCut()

    @Test
    @Config(qualifiers = GERMAN + PHONE, fontScale = 2f)
    fun `no size cuts a German text of the largest font`() = assertNothingCut()

    @Test
    fun `each layout has a size here`() {
        val layouts = (AlertWidget().sizeMode as SizeMode.Responsive).sizes
        assertEquals(emptySet<DpSize>(), layouts - SIZES)
        assertEquals(smallestSizeOf(R.xml.surface_alert_widget), WidgetScale.smallest)
        assertTrue(smallestSizeOf(R.xml.surface_stat_widget) in layouts)
    }

    private fun assertNothingCut() {
        assertEquals("", (alertProblems() + statProblems()).joinToString("\n"))
    }

    private fun alertProblems(): List<String> {
        addWidget(AlertWidgetReceiver::class)
        store { it.choose(WIDGET, WidgetChoice.Alerts(HOME.id)) }
        val smallest = smallestSizeOf(R.xml.surface_alert_widget)
        val readings = listOf(FIRING, CALM, MANY).flatMapTo(MISSING.toMutableList<Reading<AlertCounts>>(), ::readings)
        return readings.flatMap { reading ->
            store { it.copy(alerts = mapOf(HOME.id to reading)) }
            AlertWidget().problems(smallest, value = reading.last?.run { value.total.toString() }, reading = reading)
        }
    }

    private fun statProblems(): List<String> {
        addWidget(StatWidgetReceiver::class)
        store { it.choose(WIDGET, HOME_CPU) }
        val smallest = smallestSizeOf(R.xml.surface_stat_widget)
        val noData = application.getString(R.string.surface_no_data)
        val stats = listOf(SINGLE, GERMAN_VALUES, LONG_VALUE, SINGLE.copy(values = emptyList()))
        return stats.flatMapTo(MISSING.toMutableList<Reading<StatValues>>(), ::readings).flatMap { reading ->
            store { it.copy(stats = mapOf(WIDGET to reading)) }
            val value = reading.last?.run { value.values.firstOrNull()?.text ?: noData }
            StatWidget().problems(smallest, value = value, reading = reading)
        }
    }

    private fun <T> readings(value: T): List<Reading<T>> =
        listOf(readBefore(value), readBefore(value, LONG_AGO), unreachable(value))

    private fun SurfaceWidget<*>.problems(
        smallest: DpSize,
        value: String?,
        reading: Reading<*>,
    ): List<String> =
        SIZES.filter { it.width >= smallest.width && it.height >= smallest.height }.flatMap { size ->
            val view = arrange(size)
            val texts = view.descendants().filterIsInstance<TextView>().map { it.text.toString() }
            val isOld = reading.last?.run { readAt < NOW } == true
            val hasMark = view.descendants().any { it is ImageView }
            val problems =
                view.cutTexts(if (value == null) endingReasons(size, texts) else CAN_END) +
                    listOfNotNull(
                        value?.takeIf { it !in texts }?.let { "$it: missing" },
                        "no mark of an old value".takeIf { isOld && !hasMark },
                    )
            problems.map { "${javaClass.simpleName} $size ${reading.problem ?: "no problem"}: $it" }
        }

    // The largest font has no space for a whole reason in one cell of the height or two cells of the width.
    private fun endingReasons(
        size: DpSize,
        texts: Sequence<String>,
    ): Set<String> {
        val isSmall = size.width < WidgetScale.card.width || size.height < WidgetScale.lowCard.height
        val isFontLarge = application.resources.configuration.fontScale > 1f
        return if (isSmall && isFontLarge) texts.toSet() else emptySet()
    }
}
