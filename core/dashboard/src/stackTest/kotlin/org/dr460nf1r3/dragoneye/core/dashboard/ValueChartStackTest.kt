package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent.Direction
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.TrendContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent.Mapping
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Test

/** The charts of one value against another get their options and their fields from the real Grafana. */
class ValueChartStackTest {
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `a trend has its field and rising numbers`() =
        runTest {
            val app = WiredApp()
            val panel = app.panel("Engine")
            val frame = app.frame("Engine")

            assertEquals("rpm", (panel.content as TrendContent).xField)
            assertEquals(listOf("rpm", "torque", "power"), frame.fields.map { it.name })
            assertEquals(List(21) { 1000.0 + it * 250 }, (frame.fields.first().column as Column.Numbers).values)
        }

    @Test
    fun `an XY chart has its series, the limits of its points and its numbers`() =
        runTest {
            val app = WiredApp()
            val panel = app.panel("Load against temperature")
            val numbers =
                app.frame("Load against temperature").fields.associate { it.name to it.column as Column.Numbers }

            val content = panel.content as XyChartContent
            val series = XyChartContent.Series(size = Matcher.ByName("size"))
            assertEquals(Mapping.AUTO to listOf(series), content.mapping to content.series)
            val points = panel.fields.overrides.mapNotNull { it.options.points }
            assertEquals(4.0 to 20.0, points.firstNotNullOf { it.smallest } to points.firstNotNullOf { it.largest })
            assertEquals(listOf("load", "temperature", "size"), numbers.keys.toList())
            assertEquals(listOf(0.0, 30.0, 5.0), numbers.values.map { it.values.first() })
        }

    @Test
    fun `a candlestick has its style, its times and its five values`() =
        runTest {
            val app = WiredApp()
            val content = app.panel("Price").content as CandlestickContent
            val fields = app.frame("Price").fields

            assertEquals(Direction.OPEN_TO_CLOSE to false, content.direction to content.isBars)
            assertEquals(listOf("green", "red"), listOf(content.up, content.down))
            assertEquals(listOf("time", "open", "high", "low", "close", "volume"), fields.map { it.name })
            val times = (fields.first().column as Column.Times).epochMilliseconds.filterNotNull()
            assertEquals(List(40) { FIRST_TIME + it * 60_000L }, times)
        }

    private suspend fun WiredApp.panel(title: String) =
        openWithToken(profile, DASHBOARD).rows.flatMap { it.panels }.single { it.title == title }

    private suspend fun WiredApp.frame(title: String): Frame {
        val state = statesByTitle(profile, DASHBOARD).getValue(title)
        check(state is PanelState.Ready) { "The panel has the state $state" }
        assertEquals(emptyMap<String, String>(), state.data.errors)
        return state.data.frames.single()
    }

    private companion object {
        const val DASHBOARD = "dragoneye-xy"
        const val FIRST_TIME = 1_767_225_600_000L
    }
}
