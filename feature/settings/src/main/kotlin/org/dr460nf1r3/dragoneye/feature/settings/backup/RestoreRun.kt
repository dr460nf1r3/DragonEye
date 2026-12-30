package org.dr460nf1r3.dragoneye.feature.settings.backup

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.backup.Backup
import org.dr460nf1r3.dragoneye.core.backup.Backups
import org.dr460nf1r3.dragoneye.core.model.Outcome

/**
 * The restore belongs to the process and not to a screen. The app closes all screens as soon as the profiles are
 * replaced, and the restore is not complete then.
 */
class RestoreRun(
    private val backups: Backups,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow<State>(State.Idle)

    val state: StateFlow<State> = mutableState.asStateFlow()

    fun start(backup: Backup) {
        val before = state.value
        if (before == State.Running || !mutableState.compareAndSet(expect = before, update = State.Running)) return
        scope.launch {
            mutableState.value =
                when (backups.restore(backup)) {
                    is Outcome.Success -> State.Done(backup.profiles.size)
                    is Outcome.Failure -> State.Failed
                }
        }
    }

    /** Call it when the user has read the end. */
    fun forget() {
        if (state.value != State.Running) mutableState.value = State.Idle
    }

    sealed interface State {
        data object Idle : State

        data object Running : State

        data object Failed : State

        data class Done(
            val profiles: Int,
        ) : State
    }
}
