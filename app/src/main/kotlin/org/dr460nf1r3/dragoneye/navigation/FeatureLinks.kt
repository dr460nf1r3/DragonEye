package org.dr460nf1r3.dragoneye.navigation

import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.console.consoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardLinks
import org.dr460nf1r3.dragoneye.feature.health.navigation.StackHealthKey
import org.dr460nf1r3.dragoneye.feature.history.navigation.HistoryKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.RulesKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.TargetsKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceListKey

/** The [login] is read with each tap, because the active profile can change. */
internal fun Navigator.commonLinks(login: () -> NavKey): CommonLinks =
    CommonLinks(
        onOpenSettings = { open(SettingsKey) },
        onSignIn = { open(login()) },
        onOpenStackHealth = { open(StackHealthKey) },
    )

internal fun Navigator.dashboardLinks(common: CommonLinks): DashboardLinks =
    DashboardLinks(
        common = common,
        onOpenQuery = ::openQuery,
        onOpenLogs = ::openLogs,
        onShowSurrounding = ::showSurrounding,
        onOpenAlerts = { labels -> openAlertsOf(labels.map { (name, value) -> LabelMatcher(name, value) }) },
        onOpenRule = { name -> open(RulesKey(search = name)) },
    )

/** [onOpenIn] opens a screen of a profile that is possibly not the active one. */
internal fun Navigator.alertLinks(
    common: CommonLinks,
    onOpenIn: (ProfileId, NavKey) -> Unit,
): AlertLinks =
    AlertLinks(
        common = common,
        onOpenAlert = { profile, alert ->
            onOpenIn(profile, AlertKey(fingerprint = alert.value, profile = profile.value))
        },
        onOpenProfile = { open(ProfileKey(it.value)) },
        onOpenSilences = { open(SilenceListKey) },
        onOpenSilence = { open(SilenceFormKey(silence = it.value)) },
        onEditNewSilence = { profile, alert -> onOpenIn(profile, SilenceFormKey(fingerprint = alert.value)) },
        onOpenHistory = { open(HistoryKey(it?.value)) },
        onOpenRule = ::openRule,
        onShowLogs = ::showLogs,
    )

internal fun Navigator.openAlert(fingerprint: Fingerprint) = open(AlertKey(fingerprint.value))

/** An alert has its expression only if Prometheus made it. The rule of another one can still have the same name. */
internal fun Navigator.openRule(alert: Alert) {
    val query = alert.consoleQuery()
    open(if (query == null) RulesKey(search = alert.name.orEmpty()) else ConsoleKey(query))
}

internal fun Navigator.openQuery(panel: PanelExpression) {
    val mode = if (panel.isGraph) ConsoleQuery.Mode.GRAPH else ConsoleQuery.Mode.TABLE
    val source = panel.lokiSource
    val query =
        ConsoleQuery(
            expression = panel.expression,
            mode = mode,
            window = panel.window,
            language = if (source == null) QueryLanguage.PROMQL else QueryLanguage.LOGQL,
            source = source,
        )
    open(ConsoleKey(query))
}

internal fun Navigator.openAlertsOf(rule: List<LabelMatcher>) = open(AlertListKey(rule))

internal fun Navigator.openTargetsThatAreDown() = open(TargetsKey(health = ScrapeTarget.Health.DOWN))

internal fun Navigator.openRulesThatFail() = open(RulesKey(health = Rule.Health.ERROR))
