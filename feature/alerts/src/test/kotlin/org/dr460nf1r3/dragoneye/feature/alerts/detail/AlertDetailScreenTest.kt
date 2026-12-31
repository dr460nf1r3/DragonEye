package org.dr460nf1r3.dragoneye.feature.alerts.detail

import android.content.Intent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.SilenceRules
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.address.Address
import org.dr460nf1r3.dragoneye.core.ui.address.AddressOpener
import org.dr460nf1r3.dragoneye.core.ui.address.ServerAddress
import org.dr460nf1r3.dragoneye.feature.alerts.AlertBench
import org.dr460nf1r3.dragoneye.feature.alerts.NOW
import org.dr460nf1r3.dragoneye.feature.alerts.PROFILE
import org.dr460nf1r3.dragoneye.feature.alerts.alert
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.feature.alerts.occurrence
import org.dr460nf1r3.dragoneye.feature.alerts.show
import org.dr460nf1r3.dragoneye.feature.alerts.silence
import org.dr460nf1r3.dragoneye.feature.alerts.silencedBy
import org.dr460nf1r3.dragoneye.feature.alerts.undo
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1600dp")
class AlertDetailScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val alert = alert()
    private val profile =
        PROFILE.copy(
            relayUrl = "https://relay.example.org",
            silenceRules = SilenceRules(acknowledgementMinutes = 45),
        )
    private val bench = AlertBench(alert, profile = profile)
    private val opened = mutableListOf<Address>()
    private val openedSilences = mutableListOf<SilenceId>()
    private val rules = mutableListOf<Fingerprint>()
    private val logs = mutableListOf<Fingerprint>()
    private val histories = mutableListOf<Fingerprint?>()
    private val zoneOfTheMachine = TimeZone.getDefault()

    @Before
    fun travel() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
    }

    @After
    fun comeBack() {
        TimeZone.setDefault(zoneOfTheMachine)
    }

    @Test
    fun `the button acknowledges and shows the result`() {
        show()
        compose.onNodeWithText("Acknowledge").performClick()
        compose.settle()

        val draft = bench.silences.saved.single()
        assertTrue(draft.comment.startsWith("ACK!"))
        assertEquals("the profile decides how long", NOW + Duration.ofMinutes(45), draft.end)
        compose.onNodeWithText("1 alert acknowledged until", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the acknowledgement can be undone from the alert`() {
        show()
        compose.onNodeWithText("Acknowledge").performClick()
        compose.settle()
        compose.undo(bench)
    }

    @Test
    fun `a Viewer reads why the alert is not acknowledged`() {
        show()
        bench.silences.error = StackError.Forbidden(reason = null)
        compose.onNodeWithText("Acknowledge").performClick()
        compose.settle()

        compose.onNodeWithText("Your account does not have the role for this", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a Viewer reads why nothing is silenced, extended or ended`() {
        bench.source.alerts[0] = alert.silencedBy(silence())
        bench.silences.silences += silence()
        show()
        bench.silences.error = StackError.Forbidden(reason = "Viewer")

        mapOf("Extend by 1 hour" to "Not extended", "End now" to "Not ended").forEach { (action, title) ->
            compose.onNodeWithText(action).performClick()
            compose.settle()

            compose.onNodeWithText("$title. Not permitted. Nothing was changed.", substring = true).assertIsDisplayed()
            compose.onNodeWithContentDescription("Dismiss").performClick()
            compose.settle()
        }
        assertEquals(emptyList<Any>(), bench.silences.saved)
    }

    @Test
    fun `the menu silences in one step`() {
        show()
        compose.onNodeWithContentDescription("Choose how long").performClick()
        compose.settle()
        compose.onNodeWithText("1 day").performClick()
        compose.settle()

        assertEquals(
            NOW + Duration.ofDays(1),
            bench.silences.saved
                .single()
                .end,
        )
        assertEquals(
            "Silenced with DragonEye",
            bench.silences.saved
                .single()
                .comment,
        )
    }

    @Test
    fun `a silence can be extended, ended and opened`() {
        bench.source.alerts[0] = alert.silencedBy(silence())
        bench.silences.silences += silence()
        show()
        compose.onNodeWithText("Extend by 1 hour").performClick()
        compose.settle()
        compose.onNodeWithText("Silence extended until", substring = true).assertIsDisplayed()
        compose.onNodeWithText("End now").performClick()
        compose.settle()
        compose.onNodeWithText("Silence ended").assertIsDisplayed()

        compose.onNodeWithText(silence().comment).performClick()
        assertEquals(listOf(silence().id), openedSilences)
    }

    @Test
    fun `only a web address is a link`() {
        val annotations =
            mapOf("runbook" to "https://wiki.example.org/down", "note" to "intent://evil", "summary" to "x")
        bench.source.alerts[0] = alert.copy(annotations = annotations, generatorUrl = "javascript:alert(1)")
        show()
        compose.onNodeWithText("runbook").performScrollTo().performClick()
        compose.onNodeWithText("intent://evil").performClick()

        compose.onNodeWithText("Open in Prometheus").assertDoesNotExist()
        assertEquals(listOf<Address>(ServerAddress("https://wiki.example.org/down")), opened)
    }

    @Test
    fun `an occurrence without a recorded end does not look like it still fires`() {
        val start = NOW - Duration.ofDays(2)
        val occurrences =
            listOf(
                occurrence(startedAt = start, resolvedAt = null),
                occurrence(startedAt = start, resolvedAt = start + Duration.ofMinutes(7)),
            )
        bench.history.answer = { Outcome.Success(HistoryPage(occurrences, next = null)) }
        show()

        compose.onNodeWithText("end not recorded", substring = true).assertExists()
        compose.onNodeWithText("for 7 min", substring = true).assertExists()
        compose.onNodeWithText("Show the history").performScrollTo().performClick()
        assertEquals(listOf<Fingerprint?>(alert.fingerprint), histories)
    }

    @Test
    fun `without a relay the button still leads to the history, which says what is missing`() {
        val bench = AlertBench(alert)
        show(viewModel = bench.detail(alert))
        compose.onNodeWithText("Show the history").performScrollTo().performClick()

        assertEquals(listOf<Fingerprint?>(alert.fingerprint), histories)
    }

    @Test
    fun `an alert that ended says so and has no action`() {
        bench.source.alerts.clear()
        show()

        compose.onNodeWithText("This alert does not fire").assertIsDisplayed()
        compose.onNodeWithText("Acknowledge").assertDoesNotExist()
    }

    @Test
    fun `the logs of the alert are one tap away`() {
        show()
        compose.onNodeWithText("Show logs").performScrollTo().performClick()

        assertEquals(listOf(alert.fingerprint), logs)
    }

    @Test
    fun `the rule of the alert is one tap away`() {
        show()
        compose.onNodeWithText("Show the rule").performScrollTo().performClick()

        assertEquals(listOf(alert.fingerprint), rules)
    }

    @Test
    fun `the text for another app has what the page shows and no address behind a button`() {
        bench.source.alerts[0] =
            alert.copy(annotations = alert.annotations + ("runbook" to "https://wiki.example.org/secret"))
        show()
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Share").performClick()

        val chooser = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        val sent = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        assertEquals("InstanceDown", sent?.getStringExtra(Intent.EXTRA_SUBJECT))
        assertEquals(
            """
            InstanceDown
            State: Active
            Started Mar 10, 2026, 8:48 PM
            Data from Mar 10, 2026, 9:00 PM
            Times are in Asia/Tokyo

            Labels
            alertname: InstanceDown
            instance: web-1
            job: node
            severity: critical

            Annotations
            summary: web-1 does not answer
            """.trimIndent(),
            sent?.getStringExtra(Intent.EXTRA_TEXT)?.replace(oldChar = '\u202F', newChar = ' '),
        )
    }

    private fun show(viewModel: AlertDetailViewModel = bench.detail(alert)) {
        compose.show {
            CompositionLocalProvider(LocalUriHandler provides AddressOpener { opened += it }) {
                AlertDetailRoute(
                    fingerprint = alert.fingerprint.value,
                    onBack = {},
                    links =
                        AlertLinks(
                            onOpenSilence = { openedSilences += it },
                            onOpenHistory = { histories += it },
                            onOpenRule = { rules += it.fingerprint },
                            onShowLogs = { logs += it.fingerprint },
                        ),
                    viewModel = viewModel,
                )
            }
        }
    }
}
