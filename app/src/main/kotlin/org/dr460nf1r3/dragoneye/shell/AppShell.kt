package org.dr460nf1r3.dragoneye.shell

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.dr460nf1r3.dragoneye.core.ui.navigation.OwnerlessKey
import org.dr460nf1r3.dragoneye.link.LinkedScreens
import org.dr460nf1r3.dragoneye.navigation.BackStackNavigator
import org.dr460nf1r3.dragoneye.navigation.DetailNextToList
import org.dr460nf1r3.dragoneye.navigation.screenTransitions

/** Adds the screens of the features. The scope of the shared elements is the receiver of the whole app. */
internal typealias Screens = EntryProviderScope<NavKey>.(BackStackNavigator, SharedTransitionScope) -> Unit

/**
 * The back stack and the frame around the screens.
 *
 * The [gate] is between the back stack and the display. A locked app has thus no screen in the composition, but keeps
 * the back stack, the view models and the text that the user typed. The [links] open screens from outside of the app,
 * also below the lock. With another number of [userChanges], each screen that is not an [OwnerlessKey] starts again,
 * without its view model and without what the user before typed.
 */
@Composable
internal fun AppShell(
    state: ShellState.Ready,
    isMotionRemoved: Boolean,
    screens: Screens,
    modifier: Modifier = Modifier,
    destinations: Destinations = Destinations.DEFAULT,
    userChanges: Int = 0,
    links: Flow<LinkedScreens> = emptyFlow(),
    gate: @Composable (@Composable () -> Unit) -> Unit,
) {
    val backStack = rememberBackStack(state)
    val navigator = remember(backStack) { BackStackNavigator(backStack) }
    LaunchedEffect(navigator, links) { links.collect(navigator::follow) }
    val window = currentWindowAdaptiveInfoV2()
    SharedTransitionLayout(modifier) {
        val entries =
            rememberDecoratedNavEntries(
                backStack = backStack,
                entryDecorators =
                    listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                entryProvider =
                    startingAgainAfter(userChanges, entryProvider { screens(navigator, this@SharedTransitionLayout) }),
            )
        gate {
            NavigationFrame(
                destinations = destinations,
                place = destinations.placeIn(backStack),
                isWide = window.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND),
                onSelect = navigator::switchTo,
            ) {
                val transitions = screenTransitions(isMotionRemoved)
                NavDisplay(
                    entries = entries,
                    sceneStrategies = listOf(DetailNextToList(rememberListDetail(window))),
                    sharedTransitionScope = this,
                    transitionSpec = { transitions.forward() },
                    popTransitionSpec = { transitions.back() },
                    predictivePopTransitionSpec = { transitions.predictiveBack() },
                    onBack = navigator::back,
                )
            }
        }
    }
}

// The decorators forget an entry when its content key is gone.
private fun startingAgainAfter(
    userChanges: Int,
    screens: (NavKey) -> NavEntry<NavKey>,
): (NavKey) -> NavEntry<NavKey> =
    { key ->
        val entry = screens(key)
        if (key is OwnerlessKey) {
            entry
        } else {
            NavEntry(key = key, contentKey = "$userChanges ${entry.contentKey}", metadata = entry.metadata) {
                entry.Content()
            }
        }
    }

@Composable
private fun rememberBackStack(state: ShellState.Ready): NavBackStack<NavKey> =
    rememberSerializable(serializer = NavBackStackSerializer(NavKeySerializer())) {
        NavBackStack<NavKey>().apply { addAll(state.start) }
    }

@Composable
private fun rememberListDetail(window: WindowAdaptiveInfo): ListDetailSceneStrategy<NavKey> =
    rememberListDetailSceneStrategy(directive = calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth(window))
