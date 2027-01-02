package org.dr460nf1r3.dragoneye.feature.assistant.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatLinks
import org.dr460nf1r3.dragoneye.feature.assistant.instructions.InstructionsRoute
import org.dr460nf1r3.dragoneye.feature.assistant.investigation.InvestigatedAlerts
import org.dr460nf1r3.dragoneye.feature.assistant.investigation.InvestigationRoute
import org.dr460nf1r3.dragoneye.feature.assistant.overview.AssistantRoute
import org.dr460nf1r3.dragoneye.feature.assistant.setup.ConnectRoute

/** The [links] and the [alerts] are for the screen of an investigation, which has a chat and alerts on it. */
fun EntryProviderScope<NavKey>.assistantEntries(
    navigator: Navigator,
    links: ChatLinks,
    alerts: InvestigatedAlerts,
    onOpenNotifications: () -> Unit,
) {
    entry<AssistantKey> {
        AssistantRoute(
            onBack = navigator::back,
            onEditConnection = { id -> navigator.open(ConnectionKey(id.value)) },
            onEditInstructions = { navigator.open(InstructionsKey) },
            onOpenNotifications = onOpenNotifications,
        )
    }
    entry<InvestigationKey> { key ->
        InvestigationRoute(group = key.group, links = links, alerts = alerts, onBack = navigator::back)
    }
    entry<ConnectionKey> { key -> ConnectRoute(id = key.id, onBack = navigator::back) }
    entry<InstructionsKey> { InstructionsRoute(onBack = navigator::back) }
}
