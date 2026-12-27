package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.lifecycle.SavedStateHandle
import androidx.savedstate.SavedState
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.alerts.problemsAt
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceChange
import java.time.Instant

private const val FORM = "form"

/** Keeps the text of the user in [saved], because Android can end the app while the user looks at the alert. */
internal class SilenceFormEditor(
    private val saved: SavedStateHandle,
) {
    private val mutableState = MutableStateFlow<SilenceFormState>(SilenceFormState.Loading)
    val state: StateFlow<SilenceFormState> = mutableState.asStateFlow()

    /** Null until the form is open. */
    var start: SilenceFormStart? = null
        private set

    /** Null while they load. The count of the matching alerts follows each change. */
    var alerts: Outcome<List<Alert>>? = null
        set(value) {
            field = value
            edit { it }
        }

    fun open(start: SilenceFormStart) {
        this.start = start
        val before = start.before
        val form = saved.get<SavedState>(FORM)?.let { decodeFromSavedState<SilenceForm>(it) } ?: start.draft.toForm()
        val pendingStart = if (before?.state == SilenceState.PENDING) before.start else null
        show(SilenceFormState.Editing(form, isNew = before == null, start = pendingStart).counted(start.draft))
    }

    /** Shows a [state] around the form, for example the end of the work on it. */
    fun show(state: SilenceFormState) {
        mutableState.value = state
    }

    /** The problems only change after the first attempt to save. */
    fun change(
        form: SilenceForm,
        now: Instant,
    ) {
        val base = start?.draft ?: return
        saved[FORM] = encodeToSavedState(form)
        edit { editing ->
            val problems = if (editing.problems.isEmpty()) emptySet() else form.toDraft(base).problemsAt(now)
            editing.copy(form = form, problems = problems)
        }
    }

    fun edit(block: (SilenceFormState.Editing) -> SilenceFormState.Editing) {
        val base = start?.draft ?: return
        mutableState.update { if (it is SilenceFormState.Editing) block(it).counted(base) else it }
    }

    fun finish(
        end: Instant,
        change: SilenceChange,
    ) {
        saved.remove<SavedState>(FORM)
        show(SilenceFormState.Saved(end, change))
    }

    private fun SilenceFormState.Editing.counted(base: SilenceDraft) = copy(matched = form.toDraft(base).findIn(alerts))
}
