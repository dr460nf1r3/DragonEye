package org.dr460nf1r3.dragoneye.feature.dashboards.event

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationEditor
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.mostNeeded
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PrefilledWrites
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.ui.navigation.Prefill
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.AnnotationContent
import org.dr460nf1r3.dragoneye.feature.dashboards.open.LoadedDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.OpenDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.find
import javax.inject.Inject

private const val MOST_DETAILS = 100

/** Shows, writes and deletes the annotations of one [panel]. */
internal class AnnotationDesk(
    private val services: Services,
    private val dashboard: OpenDashboard,
    private val panel: PanelKey,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(DeskState())
    val state: StateFlow<DeskState> = mutableState.asStateFlow()
    private val writer = AnnotationWriter(services.editor, dashboard, scope)
    private var changes = 0

    fun handle(action: AnnotationAction) {
        val ready = dashboard.loaded ?: return
        when (action) {
            is AnnotationAction.Show -> show(ready, action.events)
            is AnnotationAction.Add -> write(ready, EventSheet.Form(id = null, draft = action.toDraft()))
            is AnnotationAction.Edit -> write(ready, action.annotation.toForm())
            is AnnotationAction.Fill -> write(ready, action.prefill.toForm())
            is AnnotationAction.AskDeletion -> ask(action.annotation)
            AnnotationAction.Delete -> delete(ready)
            is AnnotationAction.Save -> save(ready, action.draft)
            is AnnotationAction.Undo -> undo(ready, action.id)
            AnnotationAction.Close -> open(null)
            AnnotationAction.ConsumeNotice -> mutableState.update { it.copy(notice = null) }
        }
    }

    private fun open(sheet: EventSheet?) = mutableState.update { it.copy(sheet = sheet) }

    private fun show(
        ready: LoadedDashboard.Ready,
        events: List<ChartEvent>,
    ) {
        scope.launch {
            val session = services.sessions.state(ready.profile.id).first()
            val login = (session as? SessionState.SignedIn)?.run { user.login }
            val shown = events.mostNeeded(MOST_DETAILS).map { ready.toShown(it, login) }
            open(EventSheet.Details(shown, hidden = events.size - shown.size))
        }
    }

    private fun write(
        ready: LoadedDashboard.Ready,
        form: EventSheet.Form,
    ) {
        open(form)
        scope.launch {
            val tags = services.editor.tags(ready.profile)
            if (tags is Outcome.Success) propose(tags.value)
        }
    }

    // The form also works without them, so an error of this request has no message.
    private fun propose(tags: List<String>) {
        mutableState.update { state ->
            val form = state.sheet as? EventSheet.Form
            state.copy(sheet = form?.copy(knownTags = tags) ?: state.sheet)
        }
    }

    private fun save(
        ready: LoadedDashboard.Ready,
        draft: AnnotationDraft,
    ) {
        val form = (state.value.sheet as? EventSheet.Form)?.takeIf { it.isSaveable } ?: return
        change(form) {
            services.prefilled.write(form.origin) {
                if (form.id == null) {
                    create(ready, draft).then { Outcome.Success(AnnotationNotice.Created(it)) }
                } else {
                    services.editor
                        .update(profile = ready.profile, id = form.id, before = form.before, after = draft)
                        .then { Outcome.Success(AnnotationNotice.Changed) }
                }
            }
        }
    }

    private suspend fun create(
        ready: LoadedDashboard.Ready,
        draft: AnnotationDraft,
    ): Outcome<Long> {
        val id = ready.find(panel)?.id ?: return Outcome.Failure(StackError.NotFound)
        return services.editor.create(
            profile = ready.profile,
            target = AnnotationTarget.OfPanel(ready.resolved.dashboard.uid, id),
            draft = draft,
        )
    }

    private fun ask(annotation: ChartEvent.Annotation?) {
        val details = state.value.sheet as? EventSheet.Details ?: return
        open(details.copy(asked = annotation))
    }

    private fun delete(ready: LoadedDashboard.Ready) {
        val details = (state.value.sheet as? EventSheet.Details)?.takeUnless { it.isBusy } ?: return
        val id = details.asked?.id ?: return
        change(details.copy(asked = null)) { writer.delete(ready.profile, id) }
    }

    private fun undo(
        ready: LoadedDashboard.Ready,
        id: Long,
    ) {
        mutableState.update { it.copy(notice = null) }
        change(waiting = null) { writer.delete(ready.profile, id) }
    }

    // The sheet is null if none waits for the result.
    private fun change(
        waiting: EventSheet?,
        run: suspend () -> Outcome<AnnotationNotice>,
    ) {
        val change = ++changes
        waiting?.let { open(it.waitingFor(change)) }
        writer.write(run) { outcome ->
            if (scope.isActive) {
                mutableState.update { it.after(change, outcome) }
            } else {
                dashboard.show(outcome.notice)
            }
        }
    }

    /** What each desk needs of the server. */
    data class Services
        @Inject
        constructor(
            val editor: AnnotationEditor,
            val sessions: Sessions,
            val prefilled: PrefilledWrites,
        )
}

// A failure is in the sheet that waits for the change, so the user does not lose what the sheet has.
internal fun DeskState.after(
    change: Int,
    outcome: Outcome<AnnotationNotice>,
): DeskState {
    val waiting = sheet?.takeIf { it.change == change }
    return when (outcome) {
        is Outcome.Success -> copy(sheet = sheet.takeIf { waiting == null }, notice = outcome.value)
        is Outcome.Failure if waiting != null -> copy(sheet = waiting.failed(outcome.error))
        is Outcome.Failure -> copy(notice = outcome.notice)
    }
}

internal fun EventSheet.waitingFor(change: Int): EventSheet =
    when (this) {
        is EventSheet.Details -> copy(change = change, error = null)
        is EventSheet.Form -> copy(change = change, error = null)
    }

internal fun EventSheet.failed(error: StackError): EventSheet =
    when (this) {
        is EventSheet.Details -> copy(change = null, error = error)
        is EventSheet.Form -> copy(change = null, error = error)
    }

internal fun AnnotationAction.Add.toDraft() = AnnotationDraft(text = "", tags = emptyList(), start = start, end = end)

internal fun ChartEvent.Annotation.toForm() = EventSheet.Form(id = id, draft = toDraft())

internal fun Prefill<AnnotationContent>.toForm() =
    EventSheet.Form(id = values.id, draft = values.draft, before = values.before, origin = origin)
