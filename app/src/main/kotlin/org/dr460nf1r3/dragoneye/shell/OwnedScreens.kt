package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner
import org.dr460nf1r3.dragoneye.link.LinkedScreens
import org.dr460nf1r3.dragoneye.navigation.BackStackNavigator

/** What the shell does with its screens for their owner. */
internal class OwnedScreens(
    /** False while the open screens can be from another owner. The display then shows none, also not for one frame. */
    val isReady: Boolean,
    private val number: Int,
) {
    /** The navigation asks for an entry again only if its key is another one. */
    fun keysOf(backStack: List<NavKey>): List<OwnedKey> = backStack.map { OwnedKey(it, number) }

    fun entriesOf(entry: (NavKey) -> NavEntry<NavKey>): (OwnedKey) -> NavEntry<OwnedKey> =
        { key ->
            val found = entry(key.screen)
            NavEntry(key, contentKey = "${found.contentKey} ${key.number}", found.metadata) { found.Content() }
        }
}

/**
 * Closes all screens when another owner follows. The [owner] is null until the app knows it. A link can make its
 * profile the active one, so the screens of the [links] open after the ones of the former owner are closed.
 */
@Composable
internal fun rememberOwnedScreens(
    owner: ScreenOwner?,
    navigator: BackStackNavigator,
    links: Flow<LinkedScreens>,
): OwnedScreens {
    var ownership by rememberSerializable(stateSerializer = Ownership.serializer()) { mutableStateOf(Ownership()) }
    val next = owner?.let(ownership::passedTo)
    SideEffect(owner, navigator) {
        if (next != null) {
            if (next.number != ownership.number) navigator.reset()
            ownership = next
        }
    }
    LaunchedEffect(navigator, links) {
        links.collectLatest { link ->
            snapshotFlow { ownership.owner?.profile }.first { it == link.profile }
            navigator.follow(link)
        }
    }
    val isReady = if (next == null) ownership.owner == null else next.number == ownership.number
    return OwnedScreens(isReady = isReady, number = ownership.number)
}
