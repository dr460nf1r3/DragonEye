package org.dr460nf1r3.dragoneye.surface.widget

import android.view.View
import android.widget.ImageView
import androidx.annotation.XmlRes
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.SizeMode
import org.dr460nf1r3.dragoneye.core.chart.picture
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.surface.StatValue
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.core.surface.choose
import org.dr460nf1r3.dragoneye.surface.HOME
import org.dr460nf1r3.dragoneye.surface.HOME_CPU
import org.dr460nf1r3.dragoneye.surface.NOW
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.chartOf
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

private val View.hasMark: Boolean get() = descendants().any { it is ImageView }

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
        assertEquals("", (alertProblems() + statProblems() + chartProblems()).joinToString("\n"))
    }

    private fun alertProblems(): List<String> {
        addWidget(AlertWidgetReceiver::class)
        store { it.choose(WIDGET, WidgetChoice.Alerts(HOME.id)) }
        val sizes = sizesFrom(R.xml.surface_alert_widget)
        val problems =
            listOf(FIRING, CALM, MANY).flatMap { readings(it) }.flatMap { reading ->
                store { it.copy(alerts = mapOf(HOME.id to reading)) }
                AlertWidget().problems(sizes, reading) { listOf(valueOf(it.total.toString())) }
            }
        return problems + reasonProblems(AlertWidget(), sizes)
    }

    private fun statProblems(): List<String> {
        addWidget(StatWidgetReceiver::class)
        store { it.choose(WIDGET, HOME_CPU) }
        val sizes = sizesFrom(R.xml.surface_stat_widget)
        val noData = application.getString(R.string.surface_no_data)
        val stats = listOf(SINGLE, GERMAN_VALUES, REVERSED_VALUES, LONG_VALUE, SINGLE.copy(values = emptyList()))
        val problems =
            stats.flatMap { readings(it) }.flatMap { reading ->
                store { it.copy(stats = mapOf(WIDGET to reading)) }
                StatWidget().problems(sizes, reading) { stat -> stat.values.ifEmpty { listOf(valueOf(noData)) } }
            }
        return problems + reasonProblems(StatWidget(), sizes)
    }

    private fun chartProblems(): List<String> {
        val sizes = sizesFrom(R.xml.surface_chart_widget)
        val noData = application.getString(R.string.surface_no_data)
        val problems =
            listOf(ONE_LINE, THREE_LINES, MANY_LINES, chartOf()).flatMap { chart ->
                val values = (chart.picture() as Outcome.Success).value.values().ifEmpty { listOf(valueOf(noData)) }
                readings(chart.toStored()).flatMap { reading ->
                    chartWidget(reading, sizes).problems(sizes, reading) { values }
                }
            }
        return problems + reasonProblems(ChartWidget(), sizes)
    }

    private fun sizesFrom(
        @XmlRes metadata: Int,
    ): List<DpSize> {
        val smallest = smallestSizeOf(metadata)
        return SIZES.filter { it.width >= smallest.width && it.height >= smallest.height }
    }

    private fun valueOf(text: String) = StatValue(name = null, text = text, meaning = null)

    private fun <T> readings(value: T): List<Reading<T>> =
        listOf(readBefore(value), readBefore(value, LONG_AGO), unreachable(value))

    private fun <T> SurfaceWidget<*>.problems(
        sizes: List<DpSize>,
        reading: Reading<T>,
        valuesOf: (T) -> List<StatValue>,
    ): List<String> {
        val last = checkNotNull(reading.last)
        val views = views()
        return sizes.flatMap { size ->
            val view = views.arrange(size)
            val problems =
                view.cutTexts() + view.valueProblems(valuesOf(last.value)) +
                    listOf("no mark of an old value").filter { last.readAt < NOW && !view.hasMark }
            problems.map { "${javaClass.simpleName} $size ${reading.problem ?: "no problem"}: $it" }
        }
    }

    private fun reasonProblems(
        widget: SurfaceWidget<*>,
        sizes: List<DpSize>,
    ): List<String> =
        SurfaceContent.Reason.entries.flatMap { reason ->
            val words = application.graph.text().reason(reason)
            val views = reasonWidget(widget, reason).views()
            sizes.flatMap { size ->
                val view = views.arrange(size)
                val isShown = view.hasMark || words in view.shownTexts()
                val isRead = view.descendants().any { it.contentDescription?.contains(words) == true }
                val problems =
                    view.cutTexts() +
                        listOf("no text and no mark").filter { !isShown } +
                        listOf("TalkBack does not read it").filter { !isRead }
                problems.map { "${widget.javaClass.simpleName} $size $reason: $it" }
            }
        }
}
