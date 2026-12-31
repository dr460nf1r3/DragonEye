package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner
import org.dr460nf1r3.dragoneye.core.ui.navigation.LocalContentReport
import org.dr460nf1r3.dragoneye.core.ui.navigation.ScreenContent
import org.dr460nf1r3.dragoneye.link.LinkedScreens
import org.dr460nf1r3.dragoneye.navigation.BackStackNavigator

/** What the shell does with its screens for their owner. */
internal class OwnedScreens(
    /** False while the open screens can be from another owner. The display then shows none, also not for one frame. */
    val isReady: Boolean,
    private val ownership: Ownership,
    /** Another one for each owner, also when a former one returns. It changes before the screens of the old one go. */
    val number: Int,
) {
    /** The navigation asks for an entry again only if its key is another one. */
    fun keysOf(backStack: List<NavKey>): List<OwnedKey> =
        backStack.map { screen ->
            val isShared = ownership.shared.has(screen)
            OwnedKey(screen, if (isShared) ownership.shared.number else ownership.number, isShared)
        }

    /** Each screen reports to the [shown] content under its own key. */
    fun entriesOf(
        shown: ShownContent,
        entry: (NavKey) -> NavEntry<NavKey>,
    ): (OwnedKey) -> NavEntry<OwnedKey> =
        { key ->
            val found = entry(key.screen)
            NavEntry(key, contentKey = "${found.contentKey} ${key.owner}", found.metadata) {
                val report = remember(shown, key) { { content: ScreenContent? -> shown.report(key, content) } }
                CompositionLocalProvider(LocalContentReport provides report) { found.Content() }
            }
        }
}

/**
 * Closes all screens when another owner follows. The [owner] is null until the app knows it. A link can make its
 * profile the active one, so the screens of the [links] open after the ones of the former owner are closed.
 *
 * A screen that belongs to all owners stays, and with it the way back to it from an alert of another profile. The [all]
 * is null as long as the [owner] is.
 */
@Composable
internal fun rememberOwnedScreens(
    owner: ScreenOwner?,
    all: AllOwners?,
    navigator: BackStackNavigator,
    links: Flow<LinkedScreens>,
): OwnedScreens {
    var ownership by rememberSerializable(stateSerializer = Ownership.serializer()) { mutableStateOf(Ownership()) }
    val next = owner?.let { ownership.passedTo(it).withShared(all) }
    SideEffect(owner, all, navigator) {
        if (next != null) {
            if (next.number != ownership.number) navigator.reset(isKept = next.shared::has)
            ownership = next
        }
    }
    LaunchedEffect(navigator, links) {
        links.collectLatest { link ->
            snapshotFlow { ownership.owner?.profile }.first { it == link.profile }
            navigator.follow(link)
        }
    }
    val isReady =
        when {
            next == null -> ownership.owner == null
            all == null && ownership.shared.owners.isNotEmpty() -> false
            else -> ownership.hasSameOwner(next, navigator.visible)
        }
    return OwnedScreens(isReady = isReady, ownership = ownership, number = (next ?: ownership).number)
}

private fun Ownership.withShared(all: AllOwners?) = if (all == null) this else copy(shared = shared.passedTo(all))

// The shared screen stays in the display while another profile becomes the active one.
private fun Ownership.hasSameOwner(
    next: Ownership,
    visible: NavKey?,
): Boolean {
    val isSameShared = shared.number == next.shared.number
    val isShared = visible != null && shared.has(visible) && next.shared.has(visible)
    return isSameShared && (isShared || number == next.number)
}
