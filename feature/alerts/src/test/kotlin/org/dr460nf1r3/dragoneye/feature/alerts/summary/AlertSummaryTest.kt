package org.dr460nf1r3.dragoneye.feature.alerts.summary

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.feature.alerts.AlertBench
import org.dr460nf1r3.dragoneye.feature.alerts.PROFILE
import org.dr460nf1r3.dragoneye.feature.alerts.alert
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.feature.alerts.show
import org.dr460nf1r3.dragoneye.feature.alerts.silence
import org.dr460nf1r3.dragoneye.feature.alerts.silencedBy
import org.dr460nf1r3.dragoneye.feature.alerts.undo
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val WEB = alert()
private val DATABASE = alert(instance = "db-1")

@RunWith(RobolectricTestRunner::class)
class AlertSummaryTest {
    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<Pair<ProfileId, Fingerprint>>()
    private val edited = mutableListOf<Pair<ProfileId, Fingerprint>>()
    private var signIns = 0

    @Test
    fun `one alert is acknowledged from here, and the undo ends it`() {
        val bench = AlertBench(WEB)
        show(bench, WEB)
        compose.press("Acknowledge")

        assertTrue(
            bench.silences.silences
                .single()
                .isAcknowledgement,
        )
        compose.undo(bench)
    }

    @Test
    fun `one alert has the sheet for a silence, and the form opens with its labels`() {
        show(AlertBench(WEB), WEB)
        compose.press("Silence")
        compose.press("Edit all fields")

        assertEquals(listOf(PROFILE.id to WEB.fingerprint), edited)
    }

    @Test
    fun `a row opens its alert, and several alerts have no actions`() {
        show(AlertBench(WEB, DATABASE), WEB, DATABASE)
        compose.press("db-1 does not answer")

        assertEquals(listOf(PROFILE.id to DATABASE.fingerprint), opened)
        compose.onNodeWithText("Acknowledge").assertDoesNotExist()
    }

    @Test
    fun `an alert that ended after the investigation has no actions`() {
        show(AlertBench(DATABASE), WEB)

        compose.onNodeWithText("This alert does not fire").assertIsDisplayed()
        compose.onNodeWithText("Acknowledge").assertDoesNotExist()
    }

    @Test
    fun `a silenced alert says until when, and has no actions`() {
        val bench = AlertBench(WEB.silencedBy(silence()))
        bench.silences.silences += silence()
        show(bench, WEB)

        compose.onNodeWithText("Acknowledged by Kim", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Silence").assertDoesNotExist()
    }

    @Test
    fun `without a login the alert stays, and the notice opens the login`() {
        val bench = AlertBench(WEB)
        bench.source.error = StackError.SignedOut
        show(bench, WEB)

        compose.onNodeWithText("web-1 does not answer").assertIsDisplayed()
        compose.press("Sign in")
        assertEquals(1, signIns)
        compose.onNodeWithText("Acknowledge").assertDoesNotExist()
    }

    private fun show(
        bench: AlertBench,
        vararg alerts: Alert,
    ) {
        val viewModel = bench.summary()
        val links =
            AlertLinks(
                common = CommonLinks(onSignIn = { signIns++ }),
                onOpenAlert = { profile, alert -> opened += profile to alert },
                onEditNewSilence = { profile, alert -> edited += profile to alert },
            )
        compose.show {
            val snackbars = remember { SnackbarHostState() }
            Column {
                AlertSummary(viewModel, SummarizedAlerts(PROFILE.id, alerts.toList()), links)
                SnackbarHost(snackbars)
            }
            AlertSummaryFeedback(viewModel, snackbars, links)
        }
        compose.settle()
    }
}
