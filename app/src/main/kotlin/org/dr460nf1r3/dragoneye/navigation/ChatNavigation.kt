package org.dr460nf1r3.dragoneye.navigation

import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.assistant.openForm
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.time.rangeAt
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatLinks
import org.dr460nf1r3.dragoneye.feature.assistant.navigation.AssistantKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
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
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceListKey
import java.time.Clock
import java.time.ZoneId

internal fun BackStackNavigator.chatLinks(common: CommonLinks): ChatLinks =
    ChatLinks(
        onOpen = { open(it) },
        onChange = { form, action -> openForm(form, action) },
        onSettings = { open(AssistantKey) },
        onSignIn = common.onSignIn,
    )

/** Opens the [target] and below it the screens that back leads to, or nothing if it is already the current screen. */
internal fun BackStackNavigator.open(
    target: StepTarget,
    clock: Clock = Clock.systemUTC(),
) {
    val screens = target.withScreensBelow(clock)
    if (!visible.shows(screens.last())) screens.filterNot(visible::shows).forEach(::open)
}

private fun StepTarget.withScreensBelow(clock: Clock): List<NavKey> =
    when (this) {
        is StepTarget.Alerts -> listOf(AlertListKey(filter))
        is StepTarget.History -> listOf(HistoryKey(matchers = matchers, period = window.toPeriod(clock)))
        StepTarget.Silences -> listOf(SilenceListKey)
        is StepTarget.Console -> listOf(ConsoleKey(query))
        is StepTarget.Logs -> listOf(LogsKey(LogSearch(expression, window)))
        is StepTarget.Rules -> listOf(RulesKey(search = search))
        is StepTarget.Targets -> listOf(TargetsKey(search = search))
        StepTarget.Health -> listOf(StackHealthKey)
        is StepTarget.Dashboards -> listOf(if (search.isBlank()) DashboardListKey else DashboardSearchKey(search))
        is StepTarget.Dashboard -> withScreensBelow()
    }

// Only the panel gets the start. The dashboard would take it again after the user chose another time in the panel.
private fun StepTarget.Dashboard.withScreensBelow(): List<NavKey> {
    val start = DashboardStart(window, selection)
    val shownPanel = panel ?: return listOf(DashboardKey(uid, start))
    return listOf(DashboardKey(uid), FullScreenPanelKey(uid, shownPanel.value, start))
}

// A start that is missing in the other key changes nothing on the screen that is already open.
private fun NavKey?.shows(other: NavKey): Boolean =
    when {
        this is DashboardKey && other is DashboardKey -> {
            uid == other.uid && (other.start == DashboardStart() || other.start == start)
        }

        this is FullScreenPanelKey && other is FullScreenPanelKey -> {
            uid == other.uid && panel == other.panel && (other.start == DashboardStart() || other.start == start)
        }

        else -> {
            this == other
        }
    }

// The history knows only periods that end now, or fixed dates. A window that moves with the clock becomes the shortest
// of its periods that has the whole window, because dates would be another screen with each tap.
private fun TimeWindow.toPeriod(clock: Clock): HistoryPeriod {
    val now = clock.instant()
    val range = rangeAt(now, ZoneId.systemDefault())
    return when {
        range == null -> HistoryKey().period
        "now" !in from -> HistoryPeriod.Dates(range)
        else -> HistoryPeriod.Last(LastPeriod.entries.find { now - it.length <= range.start } ?: LastPeriod.MONTH)
    }
}
