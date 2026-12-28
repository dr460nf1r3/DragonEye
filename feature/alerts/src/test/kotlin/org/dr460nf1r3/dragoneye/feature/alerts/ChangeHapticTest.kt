package org.dr460nf1r3.dragoneye.feature.alerts

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.detail.AlertDetailScreen
import org.dr460nf1r3.dragoneye.feature.alerts.detail.Occurrences
import org.dr460nf1r3.dragoneye.feature.alerts.detail.toDetailState
import org.dr460nf1r3.dragoneye.feature.alerts.list.AlertListActions
import org.dr460nf1r3.dragoneye.feature.alerts.list.AlertListScreen
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class ChangeHapticTest {
    @get:Rule
    val compose = createComposeRule()

    private val haptics = FeltHaptics()
    private val first = alert(instance = "a")
    private val many = List(30) { alert(instance = "node-${it + 10}") }
    private var alerts by mutableStateOf(emptyList<Alert>())

    @Test
    fun `a refresh that changes an alert on the screen is felt once`() {
        showList(listOf(first) + many)

        assertFelt(count = 0) { alerts.map { it.copy(annotations = mapOf("summary" to "Another text")) } }
        assertFelt(count = 1) { alerts.map { if (it == alerts[0]) it.copy(state = AlertState.SILENCED) else it } }
    }

    @Test
    fun `a new alert and one that ends are felt`() {
        showList(many)

        assertFelt(count = 1) { listOf(first) + many }
        assertFelt(count = 1) { many }
    }

    @Test
    fun `a change below the end of the screen is not felt`() {
        showList(listOf(first) + many)

        assertFelt(count = 0) { alerts.dropLast(1) }
    }

    @Test
    fun `the open alert is felt when its state changes, when it ends and when it starts again`() {
        alerts = listOf(first) + many
        compose.setContent {
            Themed(haptics = haptics) {
                AlertDetailScreen(
                    state = loaded(alerts).toDetailState(first.fingerprint, Occurrences.Unavailable),
                    running = ActionState(),
                    onBack = {},
                    links = AlertLinks(),
                    onRefresh = {},
                    onEvent = {},
                )
            }
        }

        assertFelt(count = 0) { listOf(first) }
        assertFelt(count = 1) { listOf(first.copy(state = AlertState.SILENCED)) }
        assertFelt(count = 1) { emptyList() }
        assertFelt(count = 1) { listOf(first) }
    }

    private fun showList(initial: List<Alert>) {
        alerts = initial
        compose.setContent {
            Themed(haptics = haptics) {
                AlertListScreen(
                    state = listState(loaded(alerts)),
                    running = ActionState(),
                    actions = AlertListActions(),
                )
            }
        }
        compose.waitForIdle()
    }

    private fun assertFelt(
        count: Int,
        next: () -> List<Alert>,
    ) {
        compose.waitForIdle()
        val before = haptics.felt.size
        alerts = next()
        compose.waitForIdle()

        assertEquals(List(count) { HapticFeedbackType.SegmentTick }, haptics.felt.drop(before))
    }
}
