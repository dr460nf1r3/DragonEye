package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Immutable
import androidx.navigation3.runtime.NavKey

@Immutable
sealed interface ShellState {
    data object Loading : ShellState

    /** The screens that a new start of the app opens, the visible one last. */
    data class Ready(
        val start: List<NavKey>,
        /** The active profile has a Loki data source. */
        val hasLogs: Boolean = false,
    ) : ShellState
}
