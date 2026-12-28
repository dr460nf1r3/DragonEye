package org.dr460nf1r3.dragoneye.feature.dashboards.navigation

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.LocalListDetailSceneScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.ui.navigation.LIST_SCREEN
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.Notice
import org.dr460nf1r3.dragoneye.core.ui.theme.rememberIsMotionRemoved
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SharedElements
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SharedKey
import org.dr460nf1r3.dragoneye.feature.dashboards.component.listItem
import org.dr460nf1r3.dragoneye.feature.dashboards.component.sharedWith
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardRoute
import org.dr460nf1r3.dragoneye.feature.dashboards.list.DashboardListRoute
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelRoute

private const val SCENE = "dashboards"

/**
 * The [transition] must be the one of the display of the app. [onSignIn] signs in to the active profile. The [notice]
 * is a card of the app above the dashboards, and null when the app has nothing to say.
 */
fun EntryProviderScope<NavKey>.dashboardEntries(
    navigator: Navigator,
    transition: SharedTransitionScope,
    onOpenSettings: () -> Unit,
    onSignIn: () -> Unit,
    onOpenQuery: (PanelExpression) -> Unit,
    notice: @Composable () -> Notice?,
) {
    entry<DashboardListKey>(
        metadata =
            LIST_SCREEN + ListDetailSceneStrategy.listPane(sceneKey = SCENE, detailPlaceholder = { ChooseDashboard() }),
    ) {
        DashboardListRoute(
            onOpen = { uid, isRow -> navigator.open(DashboardKey(uid, isFromRow = isRow)) },
            onOpenSettings = onOpenSettings,
            onSignIn = onSignIn,
            sharedElements = rememberSharedElements(transition).unlessNextToEachOther(),
            notice = notice(),
        )
    }
    entry<DashboardKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = SCENE)) { key ->
        val elements = rememberSharedElements(transition)
        DashboardRoute(
            key = key,
            onBack = navigator::back,
            onOpenDashboard = { target -> navigator.open(DashboardKey(target.uid, target.start)) },
            onOpenPanel = { panel -> navigator.open(FullScreenPanelKey(uid = key.uid, panel = panel.value)) },
            onSignIn = onSignIn,
            sharedElements = elements,
            modifier = Modifier.sharedWith(elements.unlessNextToEachOther(), key.listItem),
        )
    }
    entry<FullScreenPanelKey> { key ->
        FullScreenPanelRoute(
            uid = key.uid,
            panel = key.panel,
            onBack = navigator::back,
            onSignIn = onSignIn,
            onOpenQuery = onOpenQuery,
            modifier =
                Modifier
                    .sharedWith(
                        rememberSharedElements(transition),
                        SharedKey.PanelCard(uid = key.uid, panel = key.panel),
                    ),
        )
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

@Composable
private fun rememberSharedElements(transition: SharedTransitionScope): SharedElements? {
    val visibility = LocalNavAnimatedContentScope.current
    val isMotionRemoved = rememberIsMotionRemoved()
    return remember(transition, visibility, isMotionRemoved) {
        if (isMotionRemoved) null else SharedElements(transition, visibility)
    }
}

// An item of the list cannot become the dashboard while the list stays visible next to it.
@Composable
@ReadOnlyComposable
private fun SharedElements?.unlessNextToEachOther(): SharedElements? =
    takeIf { LocalListDetailSceneScope.current == null }
