package org.dr460nf1r3.dragoneye

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.alertEntries
import org.dr460nf1r3.dragoneye.feature.assistant.entry.AssistantSection
import org.dr460nf1r3.dragoneye.feature.assistant.navigation.AssistantKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.dashboardEntries
import org.dr460nf1r3.dragoneye.feature.health.navigation.stackHealthEntries
import org.dr460nf1r3.dragoneye.feature.history.navigation.historyEntries
import org.dr460nf1r3.dragoneye.feature.logs.navigation.logsEntries
import org.dr460nf1r3.dragoneye.feature.notifications.navigation.NotificationSettingsKey
import org.dr460nf1r3.dragoneye.feature.notifications.navigation.notificationEntries
import org.dr460nf1r3.dragoneye.feature.query.navigation.consoleEntries
import org.dr460nf1r3.dragoneye.feature.query.navigation.queryLogEntries
import org.dr460nf1r3.dragoneye.feature.query.navigation.ruleEntries
import org.dr460nf1r3.dragoneye.feature.query.navigation.targetEntries
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginViewModel
import org.dr460nf1r3.dragoneye.feature.settings.navigation.settingsEntries
import org.dr460nf1r3.dragoneye.feature.settings.profile.alertProfileSelector
import org.dr460nf1r3.dragoneye.feature.settings.profile.profileSelector
import org.dr460nf1r3.dragoneye.feature.settings.update.startNotice
import org.dr460nf1r3.dragoneye.feature.silences.navigation.silenceEntries
import org.dr460nf1r3.dragoneye.link.LinkViewModel
import org.dr460nf1r3.dragoneye.navigation.alertLinks
import org.dr460nf1r3.dragoneye.navigation.assistantScreens
import org.dr460nf1r3.dragoneye.navigation.chatLinks
import org.dr460nf1r3.dragoneye.navigation.commonLinks
import org.dr460nf1r3.dragoneye.navigation.dashboardLinks
import org.dr460nf1r3.dragoneye.navigation.logsLinks
import org.dr460nf1r3.dragoneye.navigation.openAlert
import org.dr460nf1r3.dragoneye.navigation.openAlertsOf
import org.dr460nf1r3.dragoneye.navigation.openLogs
import org.dr460nf1r3.dragoneye.navigation.openRulesThatFail
import org.dr460nf1r3.dragoneye.navigation.openTargetsThatAreDown
import org.dr460nf1r3.dragoneye.shell.Screens
import org.dr460nf1r3.dragoneye.shell.ShellViewModel

/** The screens of all features. The login of an expired session is on the screen of the profile. */
internal fun screensOf(
    login: LoginViewModel,
    shell: ShellViewModel,
    links: LinkViewModel,
): Screens =
    { navigator, transition ->
        val common = navigator.commonLinks(login = shell::loginScreen)
        val signIn = common.onSignIn
        val isSignedOut = @Composable {
            val owner by shell.owner.collectAsStateWithLifecycle()
            owner?.user == null && owner?.profile != null
        }
        dashboardEntries(
            navigator = navigator,
            transition = transition,
            links = navigator.dashboardLinks(common),
            notice = { startNotice() },
            menu = { profileSelector() },
        )
        val openIn = { profile: ProfileId, screen: NavKey ->
            if (shell.owner.value?.profile == profile) navigator.open(screen) else links.openAbove(profile, screen)
        }
        val alertLinks = navigator.alertLinks(common, onOpenIn = openIn)
        alertEntries(
            navigator = navigator,
            transition = transition,
            links = alertLinks,
            menu = { alertProfileSelector(onOpen = { links.openAbove(it, AlertListKey()) }) },
        )
        silenceEntries(
            navigator = navigator,
            common = common,
            onOpenAlert = navigator::openAlert,
        )
        historyEntries(navigator, common, onOpenAlert = navigator::openAlert)
        consoleEntries(
            navigator = navigator,
            common = common,
            onOpenLogs = navigator::openLogs,
            isSignedOut = isSignedOut,
        )
        logsEntries(navigator, navigator.logsLinks(common), isSignedOut)
        queryLogEntries(
            navigator = navigator,
            onOpenLogs = navigator::openLogs,
            onSignIn = signIn,
            isSignedOut = isSignedOut,
        )
        targetEntries(navigator, onSignIn = signIn)
        ruleEntries(navigator, onSignIn = signIn, onOpenAlerts = navigator::openAlertsOf)
        stackHealthEntries(
            navigator = navigator,
            onSignIn = signIn,
            onOpenTargets = navigator::openTargetsThatAreDown,
            onOpenRules = navigator::openRulesThatFail,
        )
        settingsEntries(
            navigator = navigator,
            login = login,
            onOpenNotifications = { navigator.open(NotificationSettingsKey) },
            assistant = { AssistantSection(onOpen = { navigator.open(AssistantKey) }) },
        )
        assistantScreens(navigator, navigator.chatLinks(common), alertLinks)
        notificationEntries(navigator, onEditProfile = signIn)
    }
