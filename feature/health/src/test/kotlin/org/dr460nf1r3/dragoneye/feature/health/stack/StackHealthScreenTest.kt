package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth.Share
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.health.StackHealth
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.health.HEALTHY
import org.dr460nf1r3.dragoneye.feature.health.NOW
import org.dr460nf1r3.dragoneye.feature.health.PROBLEMS
import org.dr460nf1r3.dragoneye.feature.health.allAre
import org.dr460nf1r3.dragoneye.feature.health.change
import org.dr460nf1r3.dragoneye.feature.health.refused
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeStackHealthSource
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.feedConditions
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Duration
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class StackHealthScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val source = FakeStackHealthSource(HEALTHY)
    private val opened = mutableListOf<String>()

    @Test
    fun `a healthy stack shows its values and has nothing to open`() {
        show(HEALTHY)
        see("No problems found", "13.4.0", "3.16.0", "12 days, 5 hr", "None of 5 down", "None of 2 fail")
        see("15d", "3.4 GB", "Loaded 3 days ago", "0.34.0", "Ready, 2 members", "Failed notifications in 24 hours")
        see("0.3.0", "2 hr, 5 min", "4 minutes ago")
        doNotSee("Show targets", "Show rules", "Not permitted", "Not available", "Damaged storage", "Devices")
        doNotSee("Failed background tasks")
    }

    @Test
    fun `the targets and the rules with a problem open their screens`() {
        show(PROBLEMS)
        see("2 of 12 down", "Show targets")
        compose.onNodeWithText("Show targets").performClick()
        see("1 of 40 fail", "Show rules")
        compose.onNodeWithText("Show rules").performClick()

        assertEquals(listOf("targets", "rules"), opened)
    }

    @Test
    fun `each problem of a service has a text`() {
        show(PROBLEMS)
        see("9 problems", "Hidden by Grafana", "Grafana cannot use it", "1 time since the start")
        see("The last reload failed. The service still uses the configuration from 3 days ago.")
        see("Not ready", "webhook: about 12", "email: about 3")
        see("Failed background tasks", "comparison, cleanup")
    }

    @Test
    fun `a value that the role may not read is a quiet line with the reason of the server`() {
        show(refused("Viewers cannot read this"))
        see("No problems found", "The app could not read all values", "Viewers cannot read this")
        see("Uptime and configuration, Storage, Targets, Rules", "Enter the access token of the relay")
        doNotSee("Try again")
    }

    @Test
    fun `a refusal without a reason still has an explanation`() {
        show(refused(reason = null))
        see("Your account does not have the role for this", "The relay refused the access token")
    }

    @Test
    fun `a service that is not in the profile is not there`() {
        show(HEALTHY.copy(alertmanager = allAre(Reading.NotConfigured).alertmanager, relay = Reading.NotConfigured))
        see("Grafana", "Prometheus")
        doNotSee("Alertmanager", "Relay")
    }

    @Test
    fun `a missing value says what the operator has to change`() {
        val missing = allAre(Reading.NotAvailable)
        val alertmanager = HEALTHY.alertmanager.copy(metrics = missing.alertmanager.metrics)
        val prometheus = HEALTHY.prometheus.copy(storage = Reading.NotAvailable)
        show(HEALTHY.copy(prometheus = prometheus, alertmanager = alertmanager, relay = missing.relay))
        see("The service does not give this value", "Prometheus does not scrape Alertmanager")
        see("The relay is older than this app")
    }

    @Test
    fun `an error stays in its card`() {
        show(HEALTHY.copy(relay = Reading.Failed(StackError.Unreachable)))
        see("1 problem", "Server not reachable", "13.4.0", "3.16.0", "0.34.0")
    }

    @Test
    fun `an ended session has one button to sign in`() {
        show(allAre(Reading.Failed(StackError.SignedOut)))
        compose.onNodeWithText("Sign in").performClick()

        assertEquals(listOf("sign in"), opened)
    }

    @Test
    fun `the button and a pull read the stack again`() {
        show(HEALTHY)
        source.health = PROBLEMS
        compose.onNodeWithText("Check again").performClick()
        compose.waitForIdle()
        see("9 problems")

        source.health = HEALTHY
        see("Check again")
        compose.onNodeWithText("9 problems").performTouchInput { swipeDown(endY = bottom + 1500f) }
        compose.waitForIdle()
        see("No problems found")
    }

    /** The clock of the phone can be behind the clock of the server. */
    @Test
    fun `a start in the future is an uptime of less than a minute`() {
        val relay = RelayStatus(version = "0.3.0", startedAt = NOW + Duration.ofMinutes(5), devices = 3)
        show(HEALTHY.copy(relay = Reading.Known(relay)))
        see("< 1 min", "None since the start", "Devices")
    }

    @Test
    fun `a cluster has the address of each member`() {
        show(HEALTHY)
        see("10.0.0.1:9094\n10.0.0.2:9094")
    }

    @Test
    fun `a single Alertmanager has no cluster, and an empty Prometheus has no targets`() {
        val status =
            HEALTHY.alertmanager.status.change {
                it.copy(cluster = AlertmanagerStatus.Cluster(AlertmanagerStatus.State.DISABLED, emptyList()))
            }
        val nothing = Reading.Known(Share(failed = 0, total = 0))
        show(
            HEALTHY.copy(
                prometheus = HEALTHY.prometheus.copy(targets = nothing),
                alertmanager = HEALTHY.alertmanager.copy(status = status),
            ),
        )
        see("Not used")
        doNotSee("Members of the cluster")
        compose.onNode(hasText("Targets") and hasText("None")).assertExists()
    }

    @Test
    fun `without a profile the screen says where to add one`() {
        show(HEALTHY, FakeProfileStore())
        compose.onNodeWithText("No profile").assertIsDisplayed()
    }

    @Test
    fun `the back button leaves the screen`() {
        show(HEALTHY)
        compose.onNodeWithContentDescription("Back").performClick()

        assertEquals(listOf("back"), opened)
    }

    private fun see(vararg texts: String) =
        texts.forEach { text ->
            compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text, substring = true))
        }

    private fun doNotSee(vararg texts: String) =
        texts.forEach { text ->
            assertThrows(text, AssertionError::class.java) { see(text) }
        }

    private fun show(
        health: StackHealth,
        profiles: FakeProfileStore = FakeProfileStore(SAMPLE_PROFILE),
    ) {
        source.health = health
        val viewModel =
            StackHealthViewModel(
                own = profiles.own(),
                source = source,
                conditions = feedConditions(Clock.fixed(NOW, ZoneOffset.UTC)),
            )
        compose.setContent {
            Themed {
                StackHealthRoute(
                    onBack = { opened += "back" },
                    onSignIn = { opened += "sign in" },
                    onOpenTargets = { opened += "targets" },
                    onOpenRules = { opened += "rules" },
                    viewModel = viewModel,
                )
            }
        }
        compose.waitForIdle()
    }
}
