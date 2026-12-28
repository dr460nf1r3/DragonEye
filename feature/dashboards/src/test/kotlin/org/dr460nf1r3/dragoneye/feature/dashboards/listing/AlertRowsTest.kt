package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems.Unread
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelItems
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class AlertRowsTest {
    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<ListingAction>()

    @Test
    fun `a row has the state, the start and the number of the alerts`() {
        show(alerts(FIRING, PENDING, QUIET))

        listOf(
            "Firing since 11:18\u202fAM · 3 alerts",
            "severity: critical, job: node",
            "Pending since 11:55\u202fAM · 1 alert, 2 filtered out",
            "Inactive",
        ).forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `an alert that fires opens the alerts, and any other the rule`() {
        show(alerts(FIRING, PENDING, QUIET))

        listOf("TargetDown", "DiskAlmostFull", "CertificateExpires").forEach {
            compose.onNodeWithText(it).performClick()
        }

        assertEquals(
            listOf(
                ListingAction.OpenAlerts(mapOf("alertname" to "TargetDown", "severity" to "critical", "job" to "node")),
                ListingAction.OpenRule("DiskAlmostFull"),
                ListingAction.OpenRule("CertificateExpires"),
            ),
            actions,
        )
    }

    @Test
    fun `the dashboard shows the rows that fit and the number of the others`() {
        show(many())

        val rows = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().count { it.layoutInfo.isPlaced }
        val hidden = 1_000 - rows
        check(rows > 1)
        compose.onNodeWithText("+$hidden more").assertIsDisplayed()
    }

    @Test
    fun `the full screen scrolls to the last row`() {
        show(many(), isLarge = true)

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Alert 999"))

        compose.onNodeWithText("Alert 999").assertIsDisplayed()
        compose.onAllNodesWithText("more", substring = true).assertCountEquals(0)
    }

    @Test
    fun `a group has its labels as the heading`() {
        val groups =
            listOf(AlertItems.Section(mapOf("job" to "node"), listOf(FIRING)), AlertItems.Section(null, listOf(QUIET)))
        show(AlertItems(groups, count = 2), content = AlertListContent(view = AlertListContent.View.GROUPS))

        compose.onNodeWithText("job: node").assertIsDisplayed()
        compose.onNodeWithText("Without a group").assertIsDisplayed()
    }

    /** Grafana stores this if the user chose groups and then removed each label. */
    @Test
    fun `groups without a label are the whole list and have no heading`() {
        val items = AlertItems(listOf(AlertItems.Section(emptyMap(), listOf(FIRING))), count = 1)

        assertEquals(listOf(AlertLine.Alert(FIRING)), items.lines().values)
    }

    @Test
    fun `the number names the source, also if it is zero`() {
        show(alerts(), content = AlertListContent(view = AlertListContent.View.NUMBER))

        compose.onNodeWithText("0").assertIsDisplayed()
        compose.onNodeWithText("alert rules in Prometheus").assertIsDisplayed()
    }

    @Test
    fun `an empty list never claims more than the app read`() {
        show(alerts(unread = Unread(Unread.Kind.ALSO_GRAFANA)))

        compose.onNodeWithText("No alerts in Prometheus").assertIsDisplayed()
        compose.onNodeWithText("The app does not read them.", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a panel for other alerts says so and has no empty list`() {
        val texts =
            mapOf(
                Unread(Unread.Kind.GRAFANA) to "Alerts of Grafana",
                Unread(Unread.Kind.FOLDER, "Linux") to "Alerts of the folder Linux",
                Unread(Unread.Kind.SOURCE, "Mimir") to "Alerts of Mimir",
                Unread(Unread.Kind.STATES) to "Only states of Grafana",
            )
        val shown = mutableStateOf<PanelItems?>(null)
        compose.setContent {
            ShownList(shown.value, AlertListContent(), onAction = {})
        }

        texts.forEach { (unread, text) ->
            shown.value = alerts(unread = unread)
            compose.onNodeWithText(text).assertIsDisplayed()
            compose.onAllNodesWithText("No alerts", substring = true).assertCountEquals(0)
        }
    }

    @Test
    fun `a snapshot without rows does not say that there are none`() {
        show(items = null)

        compose.onNodeWithText("Not in the saved data").assertIsDisplayed()
    }

    private fun many() = alerts(*Array(1_000) { FIRING.copy(name = "Alert $it") })

    private fun show(
        items: PanelItems?,
        content: AlertListContent = AlertListContent(),
        isLarge: Boolean = false,
    ) {
        compose.setContent {
            ShownList(items = items, content = content, onAction = { actions += it }, isLarge = isLarge)
        }
    }
}
