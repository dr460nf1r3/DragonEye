package org.dr460nf1r3.dragoneye.feature.dashboards.event

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationEditor
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.feature.dashboards.open.LoadedDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.OpenDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.find
import javax.inject.Inject

/** Shows, writes and deletes the annotations of one [panel]. */
internal class AnnotationDesk(
    private val services: Services,
    private val dashboard: OpenDashboard,
    private val panel: PanelKey,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(DeskState())
    val state: StateFlow<DeskState> = mutableState.asStateFlow()

    fun handle(action: AnnotationAction) {
        val ready = dashboard.loaded ?: return
        when (action) {
            is AnnotationAction.Show -> show(ready, action.events)
            is AnnotationAction.Add -> write(ready, id = null, action.toDraft())
            is AnnotationAction.Edit -> write(ready, action.annotation.id, action.annotation.toDraft())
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
            open(EventSheet.Details(events.map { ready.toShown(it, login) }))
        }
    }

    private fun write(
        ready: LoadedDashboard.Ready,
        id: Long?,
        draft: AnnotationDraft,
    ) {
        open(EventSheet.Form(id, draft))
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
        open(form.copy(isBusy = true, error = null))
        change {
            if (form.id == null) {
                create(ready, draft).then { Outcome.Success(AnnotationNotice.Created(it)) }
            } else {
                services.editor
                    .update(ready.profile, form.id, draft)
                    .then { Outcome.Success(AnnotationNotice.Changed) }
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
            dashboardUid = ready.resolved.dashboard.uid,
            panelId = id,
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
        open(details.copy(asked = null, isBusy = true, error = null))
        change { services.delete(ready.profile, id) }
    }

    private fun undo(
        ready: LoadedDashboard.Ready,
        id: Long,
    ) {
        mutableState.update { it.copy(notice = null) }
        change { services.delete(ready.profile, id) }
    }

    // A failure is in the sheet that waits for the change, so the user does not lose what the sheet has.
    private fun change(run: suspend () -> Outcome<AnnotationNotice>) {
        scope.launch {
            val outcome = run()
            mutableState.update { state ->
                val waiting = state.sheet?.takeIf { it.isBusy }
                when (outcome) {
                    is Outcome.Success -> {
                        state
                            .copy(sheet = state.sheet.takeIf { waiting == null }, notice = outcome.value)
                    }

                    is Outcome.Failure if waiting != null -> {
                        state.copy(sheet = waiting.failed(outcome.error))
                    }

                    is Outcome.Failure -> {
                        state.copy(notice = AnnotationNotice.Failed(outcome.error))
                    }
                }
            }
            if (outcome is Outcome.Success || outcome == Outcome.Failure(StackError.AnswerLost)) {
                dashboard.noteAnnotationChange()
            }
        }
    }

    /** What each desk needs of the server. */
    class Services
        @Inject
        constructor(
            val editor: AnnotationEditor,
            val sessions: Sessions,
        ) {
            suspend fun delete(
                profile: Profile,
                id: Long,
            ): Outcome<AnnotationNotice> = editor.delete(profile, id).then { Outcome.Success(AnnotationNotice.Deleted) }
        }
}

internal fun EventSheet.failed(error: StackError): EventSheet =
    when (this) {
        is EventSheet.Details -> copy(isBusy = false, error = error)
        is EventSheet.Form -> copy(isBusy = false, error = error)
    }

internal fun AnnotationAction.Add.toDraft() = AnnotationDraft(text = "", tags = emptyList(), start = start, end = end)

internal fun ChartEvent.Annotation.toDraft() = AnnotationDraft(text = text, tags = tags, start = start, end = end)
