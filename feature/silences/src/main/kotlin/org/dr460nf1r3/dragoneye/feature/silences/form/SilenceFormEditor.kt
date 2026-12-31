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
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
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

    fun open(
        start: SilenceFormStart,
        now: Instant,
    ) {
        this.start = start
        val form = saved.get<SavedState>(FORM)?.let { decodeFromSavedState<SilenceForm>(it) } ?: start.toForm()
        val isNew = start.before == null
        show(SilenceFormState.Editing(form.countedFrom(now), isNew, hasStarted = start.hasStarted).counted(start))
    }

    fun template(now: Instant): SilenceTemplate? {
        val form = (state.value as? SilenceFormState.Editing)?.form
        return start?.let { form?.toTemplate(it, now) }
    }

    /** Shows a [state] around the form, for example the end of the work on it. */
    fun show(state: SilenceFormState) {
        mutableState.value = state
    }

    /** Also moves an end that is a period after now. The problems only change after the first attempt to save. */
    fun change(
        form: SilenceForm,
        now: Instant,
    ) {
        val start = start ?: return
        val current = form.countedFrom(now)
        saved[FORM] = encodeToSavedState(current)
        edit { editing ->
            val problems = if (editing.problems.isEmpty()) emptySet() else start.problemsOf(current, now)
            editing.copy(form = current, problems = problems)
        }
    }

    fun edit(block: (SilenceFormState.Editing) -> SilenceFormState.Editing) {
        val start = start ?: return
        mutableState.update { if (it is SilenceFormState.Editing) block(it).counted(start) else it }
    }

    fun finish(
        form: SilenceForm,
        change: SilenceChange,
    ) {
        saved.remove<SavedState>(FORM)
        show(SilenceFormState.Saved(start = form.start, end = form.end, change = change))
    }

    private fun SilenceFormState.Editing.counted(start: SilenceFormStart) =
        copy(matched = form.toDraft(start).findIn(alerts))
}
