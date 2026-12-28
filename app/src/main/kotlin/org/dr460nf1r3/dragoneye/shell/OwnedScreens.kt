package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.QueryScreenKey
import org.dr460nf1r3.dragoneye.navigation.BackStackNavigator

/** What the shell does with its screens for their owner. */
internal class OwnedScreens(
    /** False after a restart of the process until the app knows that the saved screens are for the current user. */
    val isReady: Boolean,
    private val number: Int,
) {
    /** The navigation asks for an entry again only if its key is another one. */
    fun keysOf(backStack: List<NavKey>): List<NavKey> =
        backStack.map { if (it is QueryScreenKey) OwnedKey(it, number) else it }

    fun entriesOf(entry: (NavKey) -> NavEntry<NavKey>): (NavKey) -> NavEntry<NavKey> =
        { key ->
            if (key is OwnedKey) {
                val found = entry(key.screen)
                NavEntry(key, contentKey = "${found.contentKey} ${key.number}", found.metadata) { found.Content() }
            } else {
                entry(key)
            }
        }
}

/** The [owner] is null until the app knows it. */
@Composable
internal fun rememberOwnedScreens(
    owner: QueryOwner?,
    navigator: BackStackNavigator,
): OwnedScreens {
    var ownership by rememberSerializable(stateSerializer = Ownership.serializer()) { mutableStateOf(Ownership()) }
    var isChecked by remember { mutableStateOf(ownership.owner == null) }
    SideEffect(owner, navigator) {
        if (owner != null) {
            val next = ownership.passedTo(owner)
            if (next.number != ownership.number) navigator.emptyQueries()
            ownership = next
            isChecked = true
        }
    }
    val isSame = owner != null && ownership.passedTo(owner).number == ownership.number
    return OwnedScreens(isReady = isChecked || isSame, number = ownership.number)
}
