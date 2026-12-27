package org.dr460nf1r3.dragoneye.feature.alerts.navigation

import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.LIST_SCREEN
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.detail.AlertDetailRoute
import org.dr460nf1r3.dragoneye.feature.alerts.list.AlertListRoute

private const val SCENE = "alerts"

fun EntryProviderScope<NavKey>.alertEntries(
    navigator: Navigator,
    links: AlertLinks,
) {
    entry<AlertListKey>(
        metadata =
            LIST_SCREEN + ListDetailSceneStrategy.listPane(sceneKey = SCENE, detailPlaceholder = { ChooseAlert() }),
    ) { key ->
        AlertListRoute(
            key = key,
            onOpen = { fingerprint -> navigator.open(AlertKey(fingerprint.value)) },
            onBack = navigator::back,
            links = links,
        )
    }
    entry<AlertKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = SCENE)) { key ->
        AlertDetailRoute(fingerprint = key.fingerprint, onBack = navigator::back, links = links)
    }
}

@Composable
private fun ChooseAlert() {
    Surface {
        EmptyState(
            title = stringResource(R.string.alerts_choose),
            explanation = stringResource(R.string.alerts_choose_hint),
        )
    }
}
