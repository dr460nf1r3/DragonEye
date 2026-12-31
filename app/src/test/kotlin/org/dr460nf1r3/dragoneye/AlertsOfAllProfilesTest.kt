package org.dr460nf1r3.dragoneye

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.push.work.NotificationWork
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val ALERTS = hasText("Alerts") and hasClickAction()
private val OF_WORK = hasText("work-1 does not answer")
private val DETAIL = hasText("Labels")

/** The user reads the alerts of two profiles in one list, in the real activity. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class AlertsOfAllProfilesTest : LocalGrafanaRules() {
    @Before
    fun showAll() {
        val many =
            List(20) { LocalAlert(name = "InstanceDown", summary = "home-$it does not answer", instance = "home-$it") }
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
    }

    @Test
    fun `an alert of another profile opens with its data, and back leads to the same place`() {
        showsInList("work has it")
        showsInList("work-1 does not answer")
        compose.onNode(OF_WORK).performClick()

        app.waitFor(DETAIL, "the alert of the other profile does not open")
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
