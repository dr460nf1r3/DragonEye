package org.dr460nf1r3.dragoneye.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.feature.alerts.summary.AlertSummary
import org.dr460nf1r3.dragoneye.feature.alerts.summary.AlertSummaryFeedback
import org.dr460nf1r3.dragoneye.feature.alerts.summary.SummarizedAlerts
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatLinks
import org.dr460nf1r3.dragoneye.feature.assistant.investigation.InvestigatedAlerts
import org.dr460nf1r3.dragoneye.feature.assistant.navigation.assistantEntries
import org.dr460nf1r3.dragoneye.feature.notifications.navigation.NotificationSettingsKey

/** The screens of the assistant. The one of an investigation has the rows and the actions of the alerts on it. */
internal fun EntryProviderScope<NavKey>.assistantScreens(
    navigator: Navigator,
    links: ChatLinks,
    alertLinks: AlertLinks,
) = assistantEntries(
    navigator = navigator,
    links = links,
    alerts =
        InvestigatedAlerts(
            rows = { profile, alerts -> AlertSummary(SummarizedAlerts(profile, alerts), alertLinks) },
            feedback = { snackbars -> AlertSummaryFeedback(snackbars, alertLinks) },
        ),
    onOpenNotifications = { navigator.open(NotificationSettingsKey) },
)
