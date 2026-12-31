package org.dr460nf1r3.dragoneye.feature.dashboards.navigation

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
import org.dr460nf1r3.dragoneye.core.ui.state.Notice
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SharedKey
import org.dr460nf1r3.dragoneye.feature.dashboards.component.listItem
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardRoute
import org.dr460nf1r3.dragoneye.feature.dashboards.list.DashboardListRoute
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingAction
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelRoute

private const val SCENE = "dashboards"

/**
 * The [transition] must be the one of the display of the app. The [notice] is a card of the app above the dashboards,
 * and null when the app has nothing to say. The [menu] is in the top bar of the list, next to the settings.
 */
fun EntryProviderScope<NavKey>.dashboardEntries(
    navigator: Navigator,
    transition: SharedTransitionScope,
    links: DashboardLinks,
    notice: @Composable () -> Notice?,
    menu: @Composable () -> BarMenu?,
) {
    val listPane =
        LIST_SCREEN + ListDetailSceneStrategy.listPane(sceneKey = SCENE, detailPlaceholder = { ChooseDashboard() })
    val openFromList =
        { uid: String, origin: DashboardOrigin -> navigator.open(DashboardKey(uid, origin = origin)) }
    entry<DashboardListKey>(metadata = listPane) {
        DashboardListRoute(
            onOpen = openFromList,
            onOpenSettings = links.common.onOpenSettings,
            onSignIn = links.common.onSignIn,
            sharedElements = rememberSharedElements(transition).unlessNextToEachOther(),
            notice = notice(),
            menu = menu(),
        )
    }
    entry<DashboardSearchKey>(metadata = listPane) { key ->
        DashboardListRoute(
            onOpen = openFromList,
            onOpenSettings = links.common.onOpenSettings,
            onSignIn = links.common.onSignIn,
            onBack = navigator::back,
            firstSearch = key.text,
        )
    }
    entry<DashboardKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = SCENE)) { key ->
        val elements = rememberSharedElements(transition)
        DashboardRoute(
            key = key,
            onBack = navigator::back,
            onOpenDashboard = { target -> navigator.open(DashboardKey(target.uid, target.start)) },
            onOpenPanel = { panel -> navigator.open(FullScreenPanelKey(uid = key.uid, panel = panel.value)) },
            onSignIn = links.common.onSignIn,
            onUseList = links::follow,
            sharedElements = elements,
            modifier = Modifier.sharedWith(elements.unlessNextToEachOther(), key.listItem),
        )
    }
    entry<FullScreenPanelKey> { key ->
        FullScreenPanelRoute(
            key = key,
            onBack = navigator::back,
            onSignIn = links.common.onSignIn,
            onOpenQuery = links.onOpenQuery,
            onOpenLogs = links.onOpenLogs,
            onShowSurrounding = links.onShowSurrounding,
            onOpenDashboard = { target -> navigator.open(DashboardKey(target.uid, target.start)) },
            onOpenPanel = { panel -> navigator.open(FullScreenPanelKey(uid = key.uid, panel = panel.value)) },
            onUseList = links::follow,
            modifier =
                Modifier
                    .sharedWith(
                        rememberSharedElements(transition),
                        SharedKey.PanelCard(uid = key.uid, panel = key.panel),
                    ),
        )
    }
}

private fun DashboardLinks.follow(action: ListingAction.Leave) {
    when (action) {
        is ListingAction.OpenAlerts -> onOpenAlerts(action.labels)
        is ListingAction.OpenRule -> onOpenRule(action.name)
    }
}

@Composable
private fun ChooseDashboard() {
    Surface {
        EmptyState(
            title = stringResource(R.string.dashboards_choose),
            explanation = stringResource(R.string.dashboards_choose_hint),
        )
    }
}
