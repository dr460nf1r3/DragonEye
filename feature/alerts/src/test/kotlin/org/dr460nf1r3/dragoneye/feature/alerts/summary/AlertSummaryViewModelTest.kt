package org.dr460nf1r3.dragoneye.feature.alerts.summary

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.feature.alerts.AlertBench
import org.dr460nf1r3.dragoneye.feature.alerts.alert
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.settle
import org.dr460nf1r3.dragoneye.feature.alerts.show
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AlertSummaryViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val alert = alert()
    private val bench = AlertBench(alert)

    @Test
    fun `an alert that ends while the user reads is gone after the next refresh`() =
        runTest {
            val summary = bench.summary().also { show(it.state) }
            assertEquals(listOf(alert), (summary.state.value as AlertFeed.State.Loaded).alerts)

            bench.source.alerts.clear()
            summary.refresh()
            settle()

            assertEquals(emptyList<Any>(), (summary.state.value as AlertFeed.State.Loaded).alerts)
        }
}
