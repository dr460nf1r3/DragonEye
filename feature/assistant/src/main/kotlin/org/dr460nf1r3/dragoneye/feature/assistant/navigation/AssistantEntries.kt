package org.dr460nf1r3.dragoneye.feature.assistant.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.assistant.instructions.InstructionsRoute
import org.dr460nf1r3.dragoneye.feature.assistant.overview.AssistantRoute
import org.dr460nf1r3.dragoneye.feature.assistant.setup.ConnectRoute

fun EntryProviderScope<NavKey>.assistantEntries(navigator: Navigator) {
    entry<AssistantKey> {
        AssistantRoute(
            onBack = navigator::back,
            onEditConnection = { id -> navigator.open(ConnectionKey(id.value)) },
            onEditInstructions = { navigator.open(InstructionsKey) },
        )
    }
    entry<ConnectionKey> { key -> ConnectRoute(id = key.id, onBack = navigator::back) }
    entry<InstructionsKey> { InstructionsRoute(onBack = navigator::back) }
}
