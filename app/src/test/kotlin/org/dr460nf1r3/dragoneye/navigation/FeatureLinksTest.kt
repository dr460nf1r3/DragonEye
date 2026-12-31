package org.dr460nf1r3.dragoneye.navigation

import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.health.navigation.StackHealthKey
import org.dr460nf1r3.dragoneye.feature.history.navigation.HistoryKey
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsKey
import org.dr460nf1r3.dragoneye.feature.logs.navigation.RelatedSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.SurroundingKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.QueryLogKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.RulesKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.TargetsKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceListKey
import org.dr460nf1r3.dragoneye.link.Link
import org.dr460nf1r3.dragoneye.link.toScreens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

private val WORK = ProfileId("work")

class FeatureLinksTest {
    private val alert = Fingerprint("a1")
    private var login = 0
    private val openedIn = mutableListOf<Pair<ProfileId, NavKey>>()
    private val openIn: (ProfileId, NavKey) -> Unit = { profile, screen -> openedIn += profile to screen }

    @Test
    fun `each link of the alerts opens its screen`() {
        var login = ProfileKey("home")
        val backStack = mutableListOf<NavKey>(AlertListKey())
        val navigator = BackStackNavigator(backStack)
        val links = navigator.alertLinks(navigator.commonLinks { login }, openIn)

        login = ProfileKey("work")
        links.common.onSignIn()
        links.common.onOpenSettings()
        links.onOpenSilences()
        links.onOpenSilence(SilenceId("s1"))
        links.onEditNewSilence(WORK, alert)
        links.onOpenAlert(WORK, alert)
        links.onOpenProfile(WORK)
        links.onOpenHistory(alert)
        links.onOpenHistory(null)
        links.common.onOpenStackHealth()

        val expected =
            listOf(
                AlertListKey(),
                ProfileKey("work"),
                SettingsKey,
                SilenceListKey,
                SilenceFormKey(silence = "s1"),
                ProfileKey("work"),
                HistoryKey(fingerprint = "a1"),
                HistoryKey(),
                StackHealthKey,
            )
        assertEquals(expected, backStack)
        val inProfile = listOf(WORK to SilenceFormKey(fingerprint = "a1"), WORK to AlertKey("a1", profile = "work"))
        assertEquals("the profile of the alert must be the active one first", inProfile, openedIn)
    }

    @Test
    fun `an alert of Prometheus opens its expression, and another one the rules with its name`() {
        val address = "https://prometheus.example/graph?g0.expr=up+%3D%3D+0&g0.tab=1"

        assertEquals(ConsoleKey(ConsoleQuery("up == 0")), opened { openRule(alertOf(address)) })
        assertEquals(RulesKey(search = "InstanceDown"), opened { openRule(alertOf(generatorUrl = null)) })
    }

    @Test
    fun `a query of a panel keeps its type and its period`() {
        val window = TimeWindow(from = "now-7d", to = "now-1d")
        val graph = PanelExpression(refId = "A", expression = "up", isGraph = true, window = window)

        assertEquals(ConsoleKey(ConsoleQuery("up", ConsoleQuery.Mode.GRAPH, window)), opened { openQuery(graph) })
        assertEquals(
            ConsoleKey(ConsoleQuery("up", ConsoleQuery.Mode.TABLE, window)),
            opened { openQuery(graph.copy(isGraph = false)) },
        )
        assertEquals(
            ConsoleKey(logGraph(window).copy(expression = "up")),
            opened { openQuery(graph.copy(lokiSource = "loki-2")) },
        )
    }

    @Test
    fun `the logs and the console lead to each other with the query, the period and the data source`() {
        val window = TimeWindow(from = "now-7d", to = "now-1d")
        val search = LogSearch("vector(1)", window, source = "loki-2")

        assertEquals(ConsoleKey(logGraph(window)), opened { logsLinks(CommonLinks()).onOpenNumbers(search) })
        assertEquals(LogsKey(search), opened { openLogs(logGraph(window)) })
    }

    @Test
    fun `a line of the logs and of a panel opens the lines around it, and these the logs`() {
        val stream = LogStream(mapOf("job" to "node"))
        val place = LinePlace("loki-2", LogLine(time = Instant.EPOCH, text = "started", stream = stream))
        val search = LogSearch("""{job="node"}""", TimeWindow(from = "0", to = "1"), source = "loki-2")

        assertEquals(SurroundingKey(place), opened { logsLinks(CommonLinks()).onShowSurrounding(place) })
        assertEquals(SurroundingKey(place), opened { dashboardLinks(CommonLinks()).onShowSurrounding(place) })
        assertEquals(LogsKey(search), opened { logsLinks(CommonLinks()).onOpenLogs(search) })
    }

    @Test
    fun `a rule opens its alerts, and the stack health what is wrong`() {
        val matchers = listOf(LabelMatcher(name = "alertname", value = "InstanceDown"))

        assertEquals(AlertListKey(matchers), opened { openAlertsOf(matchers) })
        assertEquals(TargetsKey(ScrapeTarget.Health.DOWN), opened { openTargetsThatAreDown() })
        assertEquals(RulesKey(health = Rule.Health.ERROR), opened { openRulesThatFail() })
    }

    @Test
    fun `a row of an alert list opens the alerts with its labels, or its rule`() {
        val labels = mapOf("alertname" to "InstanceDown", "job" to "node")
        val matchers = labels.map { (name, value) -> LabelMatcher(name, value) }

        assertEquals(AlertListKey(matchers), opened { dashboardLinks(CommonLinks()).onOpenAlerts(labels) })
        assertEquals(
            RulesKey(search = "InstanceDown"),
            opened { dashboardLinks(CommonLinks()).onOpenRule("InstanceDown") },
        )
    }

    @Test
    fun `the logs lead to the query log and to the profile, and the query log back to the logs`() {
        val common = CommonLinks(onSignIn = { login++ })

        assertEquals(QueryLogKey, opened { logsLinks(common).onOpenLog() })
        assertEquals(AlertListKey(), opened { logsLinks(common).onOpenProfile() })
        assertEquals(1, login)
        assertEquals(LogsKey(LogSearch("""{job="node"}""")), opened { openLogs("""{job="node"}""") })
    }

    @Test
    fun `an alert opens the logs of its labels around its start`() {
        val alert = alertOf(generatorUrl = null).run { copy(labels = labels + ("job" to "node")) }
        val window = TimeWindow(from = "-3600000", to = "900000")

        val expected = LogsKey(RelatedSearch(listOf(LabelMatcher(name = "job", value = "node")), window))
        assertEquals(expected, opened { alertLinks(CommonLinks(), openIn).onShowLogs(alert) })
    }

    @Test
    fun `an alert that a notification opens has its logs one step away, and back leads to the alert`() {
        val home = ProfileId("home")
        val group = Link.Group(home, mapOf("job" to "node")).toScreens(home).screens
        val backStack = group.toMutableList()
        val navigator = BackStackNavigator(backStack)

        navigator.openAlert(alert)
        navigator.alertLinks(CommonLinks(), openIn).onShowLogs(alertOf(generatorUrl = null))

        assertEquals(group + AlertKey("a1"), backStack.dropLast(1))
        assertTrue(backStack.last() is LogsKey)
        navigator.back()
        assertEquals(group + AlertKey("a1"), backStack)
    }

    @Test
    fun `a panel opens its lines with its data source, or the logs of the labels of its query`() {
        val window = TimeWindow(from = "now-7d", to = "now-1d")
        val lines = PanelLogs.Lines(refId = "A", expression = "{job=\"node\"}", source = "loki-2", window = window)
        val related = PanelLogs.Related(promql = "rate(up{job=~\"node|app\"}[5m])", window = window)

        assertEquals(LogsKey(LogSearch("{job=\"node\"}", window, "loki-2")), opened { openLogs(lines) })
        val matchers = listOf(LabelMatcher(name = "job", value = "node|app", LabelMatcher.Operation.MATCHES))
        assertEquals(LogsKey(RelatedSearch(matchers, window)), opened { openLogs(related) })
    }

    @Test
    fun `an alert opens from the silences and the history`() {
        val backStack = mutableListOf<NavKey>(SilenceListKey)
        BackStackNavigator(backStack).openAlert(alert)

        assertEquals(listOf(SilenceListKey, AlertKey("a1")), backStack)
    }

    private fun logGraph(window: TimeWindow) =
        ConsoleQuery(
            expression = "vector(1)",
            mode = ConsoleQuery.Mode.GRAPH,
            window = window,
            language = QueryLanguage.LOGQL,
            source = "loki-2",
        )

    private fun alertOf(generatorUrl: String?) =
        Alert(
            fingerprint = alert,
            labels = mapOf("alertname" to "InstanceDown"),
            annotations = emptyMap(),
            state = AlertState.ACTIVE,
            receivers = emptyList(),
            startedAt = Instant.EPOCH,
            silencedBy = emptyList(),
            generatorUrl = generatorUrl,
        )

    private fun opened(link: BackStackNavigator.() -> Unit): NavKey {
        val backStack = mutableListOf<NavKey>(AlertListKey())
        BackStackNavigator(backStack).link()
        return backStack.last()
    }
}
