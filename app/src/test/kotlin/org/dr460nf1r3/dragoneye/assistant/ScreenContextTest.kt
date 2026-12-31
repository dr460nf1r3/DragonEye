package org.dr460nf1r3.dragoneye.assistant

import androidx.compose.ui.test.ComposeTimeoutException
import androidx.navigation3.runtime.NavKey
import mockwebserver3.MockResponse
import org.dr460nf1r3.dragoneye.LocalGrafanaRules
import org.dr460nf1r3.dragoneye.core.alerts.AlertFilter
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.FullScreenPanelKey
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceListKey
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val ALERTMANAGER = "/api/datasources/proxy/uid/alerts/api/v2"
private const val ALERT = "0ae328f6a6d75f6d"
private const val LOGQL = """{job="node"}"""
private const val DASHBOARD =
    """
    {"dashboard": {"uid": "node", "title": "Node overview", "time": {"from": "now-15m", "to": "now"},
      "templating": {"list": [
        {"name": "top", "type": "custom", "query": "5,10", "current": {"text": "5", "value": "5"}}
      ]},
      "panels": [{"id": 1, "type": "timeseries", "title": "Load", "targets": [{"refId": "A", "expr": "up"}]}]}}
    """
private const val LIFE = """"startsAt": "2026-01-01T00:00:00Z", "endsAt": "2099-01-01T00:00:00Z""""

private fun alert(
    fingerprint: String,
    silences: String = "",
) = """
    {"fingerprint": "$fingerprint", "annotations": {}, "receivers": [{"name": "default"}], $LIFE,
     "updatedAt": "2026-01-01T00:00:00Z", "status": {"inhibitedBy": [], "silencedBy": [$silences],
      "state": "${if (silences.isEmpty()) "active" else "suppressed"}"},
     "labels": {"alertname": "Down", "instance": "$fingerprint"}}
    """.trimIndent()

/** The real screens with a Grafana that answers. */
@RunWith(RobolectricTestRunner::class)
class ScreenContextTest : LocalGrafanaRules() {
    private val context: ScreenContext get() = compose.runOnIdle { app.shown.current.toContext() }
    private val dashboard =
        ScreenContext.OneDashboard(
            uid = "node",
            title = "Node overview",
            window = TimeWindow(from = "now-15m", to = "now"),
            values = mapOf("top" to "5"),
        )

    @Before
    fun signIn() {
        val silence =
            """[{"id": "a", "status": {"state": "active"}, "comment": "", "createdBy": "kim", "matchers": [], $LIFE}]"""
        val alerts = listOf(alert(ALERT), alert("2"), alert("3", silences = "\"a\""))
        mapOf(
            "$ALERTMANAGER/alerts" to alerts.joinToString(prefix = "[", postfix = "]"),
            "$ALERTMANAGER/silences" to silence,
            "/api/dashboards/uid/node" to DASHBOARD,
            "/api/user/stars" to "[]",
            "/api/datasources" to "[]",
            "/api/frontend/settings" to """{"datasources": {}}""",
        ).forEach { (path, body) -> grafana.answer(path) { MockResponse(body = body) } }
        val home = grafana.profile("Home").copy(alertmanagerUid = "alerts", lokiUid = "loki")
        app.save(home)
        app.signIn(home)
    }

    @Test
    fun `the alerts and the silences tell what they show`() {
        val matcher = LabelMatcher(name = "alertname", value = "Down")
        val list = ScreenContext.Alerts(active = 2, filter = AlertFilter(matchers = listOf(matcher)))
        tells(list, AlertListKey(listOf(matcher)))
        tells(ScreenContext.Silences(active = 1), SilenceListKey)

        app.show(AlertKey(ALERT))
        compose.waitFor("the detail does not tell its alert") {
            (context as? ScreenContext.OneAlert)?.run { alert.fingerprint.value } == ALERT
        }
    }

    @Test
    fun `a dashboard and its panel tell the period and the values`() {
        tells(dashboard, DashboardKey("node"))
        tells(
            ScreenContext.Panel(dashboard = dashboard, key = PanelKey("1"), title = "Load"),
            FullScreenPanelKey(uid = "node", panel = "1"),
        )
    }

    @Test
    fun `the console and the logs tell their query, and an empty editor and the settings tell nothing`() {
        val query = ConsoleQuery("up")
        tells(ScreenContext.Query(query), ConsoleKey(query))
        tells(ScreenContext.Logs(LOGQL, LogSearch.LAST_HOUR), LogsKey(LogSearch(LOGQL)))
        tells(ScreenContext.Nothing, ConsoleKey())
        tells(ScreenContext.Nothing, LogsKey())
        tells(ScreenContext.Nothing, SettingsKey)
    }

    private fun tells(
        expected: ScreenContext,
        screen: NavKey,
    ) {
        app.show(screen)
        try {
            compose.waitFor("$screen does not tell what it shows") { context == expected }
        } catch (timeout: ComposeTimeoutException) {
            assertEquals(timeout.message, expected, context)
        }
    }
}
