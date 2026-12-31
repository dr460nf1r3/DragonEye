package org.dr460nf1r3.dragoneye.navigation

import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.alerts.AlertFilter
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.assistant.navigation.AssistantKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardOrigin
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardSearchKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.FullScreenPanelKey
import org.dr460nf1r3.dragoneye.feature.health.navigation.StackHealthKey
import org.dr460nf1r3.dragoneye.feature.history.filter.HistoryPeriod
import org.dr460nf1r3.dragoneye.feature.history.filter.LastPeriod
import org.dr460nf1r3.dragoneye.feature.history.navigation.HistoryKey
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.RulesKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.TargetsKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceListKey
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

private val NOW = Instant.parse("2026-05-01T12:00:00Z")
private val DAY = TimeWindow(from = "now-24h", to = "now")

class ChatNavigationTest {
    private val matchers = listOf(LabelMatcher(name = "team", value = "web"))
    private val backStack = mutableListOf<NavKey>(SettingsKey)
    private val navigator = BackStackNavigator(backStack)

    @Test
    fun `each source opens its screen with the values that the tool read`() {
        val filter = AlertFilter(matchers = matchers, states = setOf(AlertState.SILENCED))
        val query = ConsoleQuery("up", ConsoleQuery.Mode.GRAPH, DAY)

        twoTapsOpen(StepTarget.Alerts(filter), AlertListKey(filter))
        twoTapsOpen(StepTarget.Silences, SilenceListKey)
        twoTapsOpen(StepTarget.Console(query), ConsoleKey(query))
        twoTapsOpen(StepTarget.Logs("""{job="node"}""", DAY), LogsKey(LogSearch("""{job="node"}""", DAY)))
        twoTapsOpen(StepTarget.Rules("Disk"), RulesKey(search = "Disk"))
        twoTapsOpen(StepTarget.Targets("node"), TargetsKey(search = "node"))
        twoTapsOpen(StepTarget.Health, StackHealthKey)
        twoTapsOpen(StepTarget.Dashboards("node"), DashboardSearchKey("node"))
        twoTapsOpen(StepTarget.Dashboards(""), DashboardListKey)
        twoTapsOpen(StepTarget.Dashboard("n", window = DAY), DashboardKey("n", DashboardStart(DAY)))
    }

    @Test
    fun `the history shows at least the window that the tool read`() {
        val dates = TimeRange(start = NOW - Duration.ofDays(20), end = NOW - Duration.ofDays(10))
        val periods =
            mapOf(
                TimeWindow(from = "now-1h", to = "now") to HistoryPeriod.Last(LastPeriod.DAY),
                DAY to HistoryPeriod.Last(LastPeriod.DAY),
                TimeWindow(from = "now-3d", to = "now-2d") to HistoryPeriod.Last(LastPeriod.WEEK),
                TimeWindow(from = "now-90d", to = "now") to HistoryPeriod.Last(LastPeriod.MONTH),
                dates.toWindow() to HistoryPeriod.Dates(dates),
            )

        periods.forEach { (window, period) ->
            twoTapsOpen(StepTarget.History(matchers, window), HistoryKey(matchers = matchers, period = period))
        }
    }

    @Test
    fun `a panel opens in full screen above its dashboard`() {
        val target = StepTarget.Dashboard("n", PanelKey("2"), DAY)
        val panel = FullScreenPanelKey(uid = "n", panel = "2", start = DashboardStart(DAY))

        twoTapsOpen(target, DashboardKey("n"), panel)
        twoTapsOpen(target.copy(window = null), DashboardKey("n"), FullScreenPanelKey(uid = "n", panel = "2"))
    }

    @Test
    fun `a panel of the open dashboard opens above it`() {
        val open = DashboardKey("n", DashboardStart(DAY), origin = DashboardOrigin.RECENT)
        backStack += open

        navigator.open(StepTarget.Dashboard("n", PanelKey("2")))

        assertEquals(listOf(SettingsKey, open, FullScreenPanelKey(uid = "n", panel = "2")), backStack)
    }

    @Test
    fun `the current screen does not open again`() {
        val dashboard = DashboardKey("n", origin = DashboardOrigin.RECENT)
        val panel = FullScreenPanelKey(uid = "n", panel = "2", start = DashboardStart(DAY))

        staysAt(dashboard, StepTarget.Dashboard("n"))
        staysAt(panel, StepTarget.Dashboard("n", PanelKey("2")))
        staysAt(panel, StepTarget.Dashboard("n", PanelKey("2"), DAY))
        staysAt(SilenceListKey, StepTarget.Silences)
    }

    @Test
    fun `another time of the current screen opens it again`() {
        backStack += DashboardKey("n")

        navigator.open(StepTarget.Dashboard("n", window = DAY))

        assertEquals(DashboardKey("n", DashboardStart(DAY)), backStack.last())
    }

    @Test
    fun `the chat leads to its settings and to the login`() {
        var signIns = 0
        val links = navigator.chatLinks(CommonLinks(onSignIn = { signIns++ }))

        links.onSignIn()
        links.onSettings()
        links.onOpen(StepTarget.Health)

        assertEquals(1, signIns)
        assertEquals(listOf(SettingsKey, AssistantKey, StackHealthKey), backStack)
    }

    private fun twoTapsOpen(
        target: StepTarget,
        vararg screens: NavKey,
    ) {
        navigator.reset()

        repeat(2) { navigator.open(target, Clock.fixed(NOW + Duration.ofMinutes(it.toLong()), ZoneOffset.UTC)) }

        assertEquals("$target", listOf(SettingsKey, *screens), backStack)
    }

    private fun staysAt(
        screen: NavKey,
        target: StepTarget,
    ) {
        navigator.reset()
        backStack += screen

        navigator.open(target)

        assertEquals("$target", listOf(SettingsKey, screen), backStack)
    }
}
