package org.dr460nf1r3.dragoneye.feature.alerts.action

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.feature.alerts.AlertBench
import org.dr460nf1r3.dragoneye.feature.alerts.PROFILE
import org.dr460nf1r3.dragoneye.feature.alerts.alert
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.settle
import org.dr460nf1r3.dragoneye.feature.alerts.show
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FeedActionsViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val alert = alert()
    private val bench = AlertBench(alert)

    @Test
    fun `an acknowledgement is saved, and the feed of the screen loads again`() =
        runTest {
            val screen = bench.summary().also { show(it.state) }
            bench.source.alerts.clear()
            screen.handle(ActionEvent.Start(PROFILE.id, AlertAction.Acknowledge(listOf(alert))))
            settle()

            assertEquals(1, bench.silences.silences.count { it.isAcknowledgement })
            assertEquals(emptyList<Any>(), (screen.state.value as AlertFeed.State.Loaded).alerts)
        }
}
