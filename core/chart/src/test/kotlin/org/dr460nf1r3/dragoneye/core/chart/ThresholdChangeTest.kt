package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LOAD
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleBarGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleStat
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the user feels when a refresh takes a value over a threshold. The thresholds are at 70 and 90. */
@RunWith(RobolectricTestRunner::class)
class ThresholdChangeTest {
    @get:Rule
    val compose = createComposeRule()

    private val haptics = FeltHaptics()
    private var values by mutableStateOf<List<Double?>>(listOf(50.0, 50.0))
    private var space by mutableStateOf(0.dp)

    @Test
    fun `a stat ticks once for all values that go over a threshold`() {
        show(sampleStat())
        refresh(95.0, 75.0)
        assertTicks(1)

        refresh(96.0, 76.0)
        assertTicks(1)

        refresh(50.0, 76.0)
        assertTicks(2)
    }

    @Test
    fun `a gauge ticks`() {
        show(sampleGauge())
        refresh(95.0, 50.0)
        assertTicks(1)
    }

    @Test
    fun `a bar gauge ticks`() {
        show(sampleBarGauge(DisplayMode.BASIC))
        refresh(95.0, 50.0)
        assertTicks(1)
    }

    @Test
    fun `a panel outside the screen is silent`() {
        space = 5000.dp
        show(sampleStat())
        refresh(95.0, 50.0)
        assertTicks(0)
    }

    private fun assertTicks(count: Int) {
        assertEquals(List(count) { HapticFeedbackType.SegmentTick }, haptics.felt)
    }

    private fun refresh(vararg next: Double) {
        compose.runOnIdle { values = next.toList() }
        compose.waitForIdle()
    }

    private fun show(content: PanelContent) {
        val panel = samplePanel(content, SAMPLE_LOAD)
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Spacer(Modifier.height(space))
                        val frames = values.mapIndexed { index, value -> sampleSeries("web-$index", listOf(value)) }
                        PanelChart(panel, sampleData(*frames.toTypedArray()))
                    }
                }
            }
        }
        compose.waitForIdle()
    }
}
