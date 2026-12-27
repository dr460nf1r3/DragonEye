package org.dr460nf1r3.dragoneye.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.NavKey

/**
 * Puts the navigation next to the [content]: a rail in a wide window, otherwise a bar. The bar is only on the
 * [destinations] themselves, so a screen below them has the full height. The rail stays and marks the destination
 * that the user came from.
 *
 * A single destination needs no navigation, so there is none.
 */
@Composable
internal fun NavigationFrame(
    destinations: Destinations,
    place: Place,
    isWide: Boolean,
    onSelect: (NavKey) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val hasChoice = destinations.all.size > 1
    Row(modifier.fillMaxSize()) {
        if (hasChoice && isWide) DestinationRail(destinations, place.destination, onSelect)
        Column(Modifier.weight(1f)) {
            val hasBar = hasChoice && !isWide && place.isOnTop
            Box(Modifier.weight(1f).consumeWindowInsets(insetsOfNavigation(hasBar, hasRail = hasChoice && isWide))) {
                content()
            }
            if (hasBar) DestinationBar(destinations, place.destination, onSelect)
        }
    }
}

@Composable
private fun insetsOfNavigation(
    hasBar: Boolean,
    hasRail: Boolean,
): WindowInsets =
    when {
        hasBar -> WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
        hasRail -> WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
        else -> WindowInsets()
    }

@Composable
private fun DestinationBar(
    destinations: Destinations,
    current: NavKey?,
    onSelect: (NavKey) -> Unit,
) {
    ShortNavigationBar {
        destinations.all.forEach { destination ->
            ShortNavigationBarItem(
                selected = destination.key == current,
                onClick = { onSelect(destination.key) },
                icon = { DestinationIcon(destination) },
                label = { DestinationLabel(destination) },
            )
        }
    }
}

@Composable
private fun DestinationRail(
    destinations: Destinations,
    current: NavKey?,
    onSelect: (NavKey) -> Unit,
) {
    WideNavigationRail {
        destinations.all.forEach { destination ->
            WideNavigationRailItem(
                selected = destination.key == current,
                onClick = { onSelect(destination.key) },
                icon = { DestinationIcon(destination) },
                label = { DestinationLabel(destination) },
                railExpanded = false,
            )
        }
    }
}

@Composable
private fun DestinationIcon(destination: TopLevelDestination) {
    Icon(painter = painterResource(destination.icon), contentDescription = null)
}

@Composable
private fun DestinationLabel(destination: TopLevelDestination) {
    Text(stringResource(destination.label))
}
