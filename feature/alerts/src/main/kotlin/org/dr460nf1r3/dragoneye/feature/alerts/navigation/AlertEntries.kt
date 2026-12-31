package org.dr460nf1r3.dragoneye.feature.alerts.navigation

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.layout.BarMenu
import org.dr460nf1r3.dragoneye.core.ui.navigation.LIST_SCREEN
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.core.ui.navigation.rememberSharedElements
import org.dr460nf1r3.dragoneye.core.ui.navigation.sharedWith
import org.dr460nf1r3.dragoneye.core.ui.navigation.unlessNextToEachOther
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.detail.AlertDetailRoute
import org.dr460nf1r3.dragoneye.feature.alerts.list.AlertListRoute

private const val SCENE = "alerts"

/**
 * The [transition] must be the one of the display of the app. The [menu] is for the list of the navigation bar, and
 * another feature has it, because this one does not know the profiles.
 */
fun EntryProviderScope<NavKey>.alertEntries(
    navigator: Navigator,
    transition: SharedTransitionScope,
    links: AlertLinks,
    menu: @Composable () -> BarMenu? = { null },
) {
    entry<AlertListKey>(
        metadata =
            LIST_SCREEN + ListDetailSceneStrategy.listPane(sceneKey = SCENE, detailPlaceholder = { ChooseAlert() }),
    ) { key ->
        AlertListRoute(
            key = key,
            onBack = navigator::back,
            links = links,
            menu = if (key.isOfNavigationBar) menu() else null,
            sharedElements = rememberSharedElements(transition).unlessNextToEachOther(),
        )
    }
    entry<AlertKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = SCENE)) { key ->
        AlertDetailRoute(
            fingerprint = key.fingerprint,
            onBack = navigator::back,
            links = links,
            modifier = Modifier.sharedWith(rememberSharedElements(transition).unlessNextToEachOther(), key),
        )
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
