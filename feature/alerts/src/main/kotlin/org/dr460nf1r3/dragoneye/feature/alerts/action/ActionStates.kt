package org.dr460nf1r3.dragoneye.feature.alerts.action

import dagger.hilt.android.scopes.ViewModelScoped
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.model.finishWrite
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState.Running
import org.dr460nf1r3.dragoneye.feature.alerts.feed.SilenceChanges
import javax.inject.Inject

/** What one screen shows about its actions, for one silence and for a selection. */
@ViewModelScoped
internal class ActionStates
    @Inject
    constructor(
        private val changes: SilenceChanges,
    ) {
        private val states = MutableStateFlow(ActionState())

        val state: StateFlow<ActionState> = states.asStateFlow()

        fun ask(question: ActionState.Question) = states.update { it.copy(question = question) }

        fun choose(choice: SilenceChoice) = states.update { it.copy(choice = choice) }

        fun cancel() = states.update { it.copy(question = null, choice = null) }

        fun show(notice: ActionNotice) {
            if (notice.isChangePossible) changes.add()
            states.update { it.copy(notice = notice, count = it.count + 1) }
        }

        fun hide(notice: ActionNotice) = states.update { if (it.notice == notice) it.copy(notice = null) else it }

        /** Does nothing while another action is about the same alert or silence. The [write] outlives the screen. */
        suspend fun run(
            actions: List<Running>,
            write: suspend () -> Unit,
        ) {
            if (actions.none(states.value::isRunning)) {
                states.update {
                    it.copy(running = it.running + actions, question = null, choice = null, notice = null)
                }
                finishWrite(write)
                states.update { it.copy(running = it.running - actions.toSet()) }
            }
        }
    }
