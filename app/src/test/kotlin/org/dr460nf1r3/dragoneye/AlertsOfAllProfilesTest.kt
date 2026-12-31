package org.dr460nf1r3.dragoneye

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.push.work.NotificationWork
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val ALERTS = hasText("Alerts") and hasClickAction()
private val OF_WORK = hasText("work-1 does not answer")
private val DETAIL = hasText("Labels")
private val DETAIL_LIST = hasScrollToNodeAction() and hasAnyDescendant(DETAIL)

private const val HOME_COUNT = 20
private const val ALERT_COUNT = HOME_COUNT + 3

/** The user reads the alerts of two profiles in one list, in the real activity. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class AlertsOfAllProfilesTest : LocalGrafanaRules() {
    @Before
    fun showAll() {
        val many =
            List(HOME_COUNT) { index ->
                val instance = "home-$index"
                LocalAlert(name = "InstanceDown", summary = "$instance does not answer", instance = instance)
            }
        val home = grafana.profileWith("Homelab", many + LocalAlert(name = "SameLabels", summary = "home has it"))
        val work =
            grafana.profileWith(
                "Work",
                listOf(
                    LocalAlert(name = "SameLabels", summary = "work has it"),
                    LocalAlert(name = "Work", summary = "work-1 does not answer"),
                ),
            )
        app.save(home, work, grafana.profile("Club"))
        listOf(home, work).forEach(app::signIn)
        openAlerts()
        choose(from = "Homelab", to = "All profiles")
        app.waitFor(hasText("3 profiles"), "the list does not show all profiles")
        app.waitFor(hasText("$ALERT_COUNT"), "the alerts of a profile are missing")
    }

    @Test
    fun `an alert of another profile opens with its data, and back leads to the same place`() {
        showsInList("work has it")
        openAlertOfWork()
        compose.onNode(OF_WORK).assertIsDisplayed()
        assertEquals("Work", active())
        app.goBack()

        app.waitFor(hasText("3 profiles"), "back does not lead to the list")
        app.waitFor(OF_WORK, "the list is at another place")
        compose.onNode(OF_WORK).assertIsDisplayed()
        showsInList("home has it")
    }

    @Test
    fun `the choice stays when the user leaves the list, and one profile ends it`() {
        app.goBack()
        openAlerts()
        app.waitFor(hasText("3 profiles"), "the list forgets the choice")

        choose(from = "All", to = "Work")

        app.waitFor(OF_WORK, "the list of the chosen profile does not open")
        compose.onNode(hasText("3 profiles")).assertDoesNotExist()
        compose.onNode(hasText("home has it")).assertDoesNotExist()
        assertEquals("Work", active())
    }

    @Test
    fun `the silences, the rule and the logs of an alert of another profile are from its data sources`() {
        openAlertOfWork()

        listOf("Show the rule" to "prometheus", "Show logs" to "loki").forEach { (button, source) ->
            compose.onNode(DETAIL_LIST).performScrollToNode(hasText(button))
            compose.onNodeWithText(button).performClick()
            compose.waitFor("$button does not ask the server of the alert") { isAsked("$source-Work") }
            assertEquals("$button asks another profile", false, isAsked("$source-Homelab"))
            app.goBack()
            app.waitFor(DETAIL_LIST, "back does not lead to the alert")
        }
        assertEquals(true, isAsked("alertmanager-Work/api/v2/silences"))
    }

    @Test
    fun `back first ends a selection of alerts and stays in the list`() {
        showsInList("work has it")
        compose.onNode(hasText("work has it")).performTouchInput { longClick() }
        app.waitFor(hasText("1 selected"), "touch and hold selects nothing")

        app.goBack()

        app.waitFor(hasText("3 profiles"), "back leaves the list")
        compose.onNode(hasText("1 selected")).assertDoesNotExist()
    }

    private fun isAsked(source: String) = grafana.asked.any { source in it }

    private fun openAlertOfWork() {
        showsInList("work-1 does not answer")
        compose.onNode(OF_WORK).performClick()
        app.waitFor(DETAIL, "the alert of the other profile does not open")
    }

    private fun openAlerts() {
        app.waitFor(ALERTS, "there is no navigation bar")
        compose.onNode(ALERTS).performClick()
    }

    private fun showsInList(text: String) {
        app.waitFor(hasScrollToNodeAction(), "there is no list")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
        compose.onNode(hasText(text)).assertIsDisplayed()
    }

    private fun active(): String? {
        val work = EntryPointAccessors.fromApplication<NotificationWork>(compose.activity.application)
        return runBlocking { work.profiles().active.first() }?.name
    }
}
