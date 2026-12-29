package org.dr460nf1r3.dragoneye.feature.history.timeline

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.history.HistoryEnvironment
import org.dr460nf1r3.dragoneye.feature.history.PROFILE
import org.dr460nf1r3.dragoneye.feature.history.filter.HistoryPeriod
import org.dr460nf1r3.dragoneye.feature.history.filter.daysFrom
import org.dr460nf1r3.dragoneye.feature.history.navigation.HistoryKey
import org.dr460nf1r3.dragoneye.feature.history.occurrence
import org.dr460nf1r3.dragoneye.feature.history.page
import org.dr460nf1r3.dragoneye.feature.history.toFiringAlert
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.milliseconds

private const val DISK = "DiskFull"
private const val NODE = "NodeDown"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class HistoryScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private val firing = occurrence(id = 1, end = null, name = DISK, severity = "critical")
    private val environment =
        HistoryEnvironment { page(firing, occurrence(id = 2, name = NODE)) }.apply {
            alerts.alerts += firing.toFiringAlert()
        }
    private val opened = mutableListOf<String>()

    @Test
    fun `an alert that fires opens its page, and one that ended only its history`() {
        show()
        compose.onNodeWithText(DISK).performClick()
        compose.onNodeWithText("Open alert").performClick()
        compose.onAllNodesWithText("Last notification").assertCountEquals(0)
        compose.onNodeWithText(NODE).performClick()
        compose.onAllNodesWithText("Open alert").assertCountEquals(0)
        compose.onNodeWithText("All times of this alert").performClick()

        assertEquals(listOf("alert $DISK", "history $NODE"), opened)
    }

    @Test
    fun `a label of an entry becomes a filter that the user can remove`() {
        show()
        compose.onNodeWithText(NODE).performClick()
        compose.onNodeWithText("severity: warning").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(listOf(LabelMatcher(name = "severity", value = "warning")), lastMatchers())

        compose.onNodeWithText("severity=\"warning\"").performClick()
        compose.waitForIdle()
        assertEquals(emptyList<LabelMatcher>(), lastMatchers())
    }

    @Test
    fun `a typed filter that is not valid stays in the field and says why`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("critical")
        compose.onNodeWithContentDescription("Add the label filter").performClick()
        compose.onNodeWithText("Write a label", substring = true).assertIsDisplayed()

        compose.onNode(hasSetTextAction()).performTextInput("=~\"x|y\"")
        compose.onAllNodesWithText("Write a label", substring = true).assertCountEquals(0)
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.waitForIdle()

        assertEquals(listOf("critical=~\"x|y\""), lastMatchers().map { it.toString() })
    }

    @Test
    fun `the end of the list loads the next page`() {
        environment.history.answer = { query ->
            val first = query.before?.let { 21L } ?: 1L
            page(*Array(20) { occurrence(id = first + it) }, next = if (query.before == null) 20 else null)
        }
        show()
        assertEquals(1, environment.history.queries.size)

        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Alert40"))
        compose.onNodeWithText("Alert40").assertIsDisplayed()
        assertEquals(listOf(null, 20L), environment.history.queries.map { it.before })
    }

    @Test
    fun `a page that fails is only asked again after a tap`() {
        environment.history.answer = { query ->
            delay(100.milliseconds)
            if (query.before == null) page(firing, next = 1) else Outcome.Failure(StackError.Forbidden(reason = null))
        }
        show()
        repeat(10) { settle() }
        compose.onNodeWithText("The relay refused the access token", substring = true).assertIsDisplayed()
        assertEquals(2, environment.history.queries.size)

        environment.history.answer = { page(occurrence(id = 2, name = NODE)) }
        compose.onNodeWithText("Try again").performClick()
        settle()
        compose.onNodeWithText(NODE).assertIsDisplayed()
    }

    @Test
    fun `a pull loads the list again`() {
        show()
        environment.history.answer = { page(occurrence(id = 3, name = "New")) }
        compose.onNodeWithText(DISK).performTouchInput { swipeDown(endY = bottom + 1500f) }
        compose.waitForIdle()

        compose.onNodeWithText("New").assertIsDisplayed()
    }

    @Test
    fun `the period buttons change the query`() {
        show()
        compose.onNodeWithText("30 days").performClick().assertIsOn()
        compose.waitForIdle()

        val range =
            environment.history.queries
                .last()
                .range
        assertEquals(30, Duration.between(range.start, range.end).toDays())
    }

    @Test
    fun `the dates dialog opens with the chosen days`() {
        val day = LocalDate.of(2026, 12, 24)
        val dates = HistoryPeriod.Dates(daysFrom(first = day, last = day.plusDays(1), zone = ZoneId.systemDefault()))
        show(period = dates)
        compose.onNodeWithText("Dates").assertIsOn().performClick()
        compose.onNodeWithText("OK").performClick()
        compose.waitForIdle()

        assertEquals(
            dates.range,
            environment.history.queries
                .last()
                .range,
        )
        compose.onAllNodesWithText("OK").assertCountEquals(0)
    }

    @Test
    fun `the open entry survives a restart of the screen`() {
        show()
        compose.onNodeWithText(NODE).performClick()
        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("Last notification").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1200dp-h800dp")
    fun `a wide window shows the entry next to the list`() {
        show()
        compose.onNodeWithText("Choose an alert").assertIsDisplayed()
        compose.onNodeWithText(NODE).performClick()

        compose.onNodeWithText("Last notification").assertIsDisplayed()
        compose.onNodeWithText(DISK).assertIsDisplayed()
    }

    @Test
    fun `the history of one alert has its name and no label filter`() {
        environment.history.answer = { page(occurrence(id = 2, name = NODE)) }
        show(HistoryKey(NODE))
        compose.onNodeWithText("$NODE ·\u00A0").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
        compose.onNodeWithText("Resolved after", substring = true).performClick()

        compose.onAllNodesWithText("All times of this alert").assertCountEquals(0)
    }

    // Compose does not wait for the delays of the view model.
    private fun settle() {
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)
        compose.waitForIdle()
    }

    @Test
    fun `a profile without a relay leads to the settings`() {
        runBlocking { environment.profiles.save(PROFILE.copy(relayUrl = null)) }
        show()

        compose.onNodeWithText("No relay").assertIsDisplayed()
        compose.onNodeWithText("Open settings").performClick()

        assertEquals(listOf("settings"), opened)
    }

    private fun lastMatchers() =
        environment.history.queries
            .last()
            .matchers

    private fun show(
        key: HistoryKey = HistoryKey(),
        period: HistoryPeriod? = null,
    ) {
        val viewModel = environment.open(key.fingerprint)
        period?.let(viewModel::show)
        restoration.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                HistoryRoute(
                    key = key,
                    onBack = {},
                    common = CommonLinks(onOpenSettings = { opened += "settings" }),
                    onOpenAlert = { fingerprint: Fingerprint -> opened += "alert ${fingerprint.value}" },
                    onOpenHistory = { fingerprint: Fingerprint -> opened += "history ${fingerprint.value}" },
                    viewModel = viewModel,
                )
            }
        }
        compose.waitForIdle()
    }
}
