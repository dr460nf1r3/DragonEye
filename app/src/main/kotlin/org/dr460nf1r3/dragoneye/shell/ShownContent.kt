package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.dr460nf1r3.dragoneye.core.ui.navigation.ScreenContent

/**
 * What the visible screens show. Only a composable that reads [current] composes again for a new value, so read it in
 * the smallest one. A screen takes its content away when it closes, also behind the app lock.
 */
@Stable
internal class ShownContent {
    private val contents = mutableStateMapOf<OwnedKey, ScreenContent>()
    private var screens by mutableStateOf(emptyList<OwnedKey>())

    /** Next to each other, the detail counts before its list. Null if no visible screen has a content. */
    val current: ScreenContent? get() = screens.asReversed().firstNotNullOfOrNull(contents::get)

    /** The open [screens], the last one on top. A screen that is not in it can still be visible while it moves out. */
    fun follow(screens: List<OwnedKey>) {
        this.screens = screens
    }

    fun report(
        screen: OwnedKey,
        content: ScreenContent?,
    ) {
        if (content == null) contents -= screen else contents[screen] = content
    }
}
