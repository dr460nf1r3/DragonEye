package org.dr460nf1r3.dragoneye.feature.dashboards.event

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRights
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelState
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelViewModel
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.feature.dashboards.snapshot
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.Duration

private val DRAFT = AnnotationDraft(text = "Restarted", tags = listOf("deploy"), start = NOW, end = null)

class AnnotationDeskTest {
    @get:Rule
    val main = MainDispatcher()

    private val screens = ScreenEnvironment().apply { serve(ANNOTATED) }
    private val editor = screens.editor

    @Test
    fun `a new annotation belongs to the panel, and the chart reads it`() =
        runTest {
            val viewModel = openPanel(screens)
            val reads = screens.viewer.eventRequests.size
            viewModel.send(AnnotationAction.Add(start = NOW, end = null), AnnotationAction.Save(DRAFT))

            assertEquals(listOf(AnnotationTarget.OfPanel(UID, PANEL_ID)), editor.targets)
            assertEquals(mapOf(1L to DRAFT), editor.annotations)
            assertEquals(DeskState(notice = AnnotationNotice.Created(id = 1)), viewModel.annotations.state.value)
            assertEquals(reads + 1, screens.viewer.eventRequests.size)
        }

    @Test
    fun `the details of too many events have the alerts that fire and then the newest events`() =
        runTest {
            val viewModel = openPanel(screens)
            val old = FIRING.copy(start = NOW - Duration.ofDays(20))
            val notes = List(5_000) { OWN.copy(id = it.toLong(), start = NOW - Duration.ofMinutes(it.toLong())) }

            viewModel.send(AnnotationAction.Show(notes.reversed() + old))

            val details = viewModel.annotations.state.value.sheet as? EventSheet.Details
            assertEquals(listOf(old) + notes.take(99), details?.run { events.map { it.event } })
            assertEquals(4_901, details?.hidden)
        }

    @Test
    fun `the details of a few events keep the order of the chart`() =
        runTest {
            val viewModel = openPanel(screens)
            viewModel.send(AnnotationAction.Show(listOf(OWN, FOREIGN, FIRING)))

            val details = viewModel.annotations.state.value.sheet as? EventSheet.Details
            assertEquals(listOf(OWN, FOREIGN, FIRING) to 0, details?.run { events.map { it.event } to hidden })
        }

    @Test
    fun `undo deletes the new annotation`() =
        runTest {
            val viewModel = openPanel(screens)
            viewModel.send(AnnotationAction.Add(start = NOW, end = null), AnnotationAction.Save(DRAFT))
            viewModel.send(AnnotationAction.Undo(id = 1))

            assertEquals(emptyMap<Long, AnnotationDraft>(), editor.annotations)
            assertEquals(DeskState(notice = AnnotationNotice.Deleted), viewModel.annotations.state.value)
        }

    @Test
    fun `a failure keeps the form open, and the user can save again`() =
        runTest {
            val viewModel = openPanel(screens)
            editor.error = StackError.Unreachable
            viewModel.send(AnnotationAction.Add(start = NOW, end = null), AnnotationAction.Save(DRAFT))

            val form = viewModel.form()
            assertEquals(StackError.Unreachable, form.error)
            assertEquals(false, form.isBusy)
            assertNull(viewModel.annotations.state.value.notice)
            editor.error = null
            viewModel.send(AnnotationAction.Save(DRAFT))
            assertEquals(1, editor.annotations.size)
        }

    @Test
    fun `a new annotation whose answer got lost is not sent again, and the chart reads what exists`() =
        runTest {
            val viewModel = openPanel(screens)
            viewModel.send(AnnotationAction.Add(start = NOW, end = null))
            assertEquals(1, viewModel.readsAfterLost(AnnotationAction.Save(DRAFT)))
            assertEquals(StackError.AnswerLost, viewModel.form().error)

            viewModel.send(AnnotationAction.Save(DRAFT))

            assertEquals(mapOf(1L to DRAFT), editor.annotations)
        }

    @Test
    fun `a change whose answer got lost can be saved again, because it has the same result`() =
        runTest {
            editor.annotations[1] = DRAFT
            val change = AnnotationAction.Save(DRAFT.copy(text = "New text"))
            val viewModel = openPanel(screens)
            viewModel.send(AnnotationAction.Show(listOf(OWN)), AnnotationAction.Edit(OWN))
            assertEquals(1, viewModel.readsAfterLost(change))
            assertEquals(StackError.AnswerLost, viewModel.form().error)

            viewModel.send(change)

            assertEquals(DeskState(notice = AnnotationNotice.Changed), viewModel.annotations.state.value)
        }

    @Test
    fun `a change of the tags keeps the text that another person changed in the meantime`() =
        runTest {
            editor.annotations[1] = OWN.toDraft().copy(text = "Text of another person")
            val viewModel = openPanel(screens)
            viewModel.send(AnnotationAction.Show(listOf(OWN)), AnnotationAction.Edit(OWN))

            viewModel.send(AnnotationAction.Save(OWN.toDraft().copy(tags = listOf("new"))))

            val saved = editor.annotations.values.single()
            assertEquals("Text of another person" to listOf("new"), saved.text to saved.tags)
        }

    @Test
    fun `a deletion and an undo whose answer got lost say so, and the chart reads what exists`() =
        runTest {
            editor.annotations += mapOf(1L to DRAFT, 2L to DRAFT)
            val viewModel = openPanel(screens)
            viewModel.send(AnnotationAction.Show(listOf(OWN)), AnnotationAction.AskDeletion(OWN))
            assertEquals(1, viewModel.readsAfterLost(AnnotationAction.Delete))
            assertEquals(StackError.AnswerLost, viewModel.details().error)

            viewModel.send(AnnotationAction.Close)
            assertEquals(1, viewModel.readsAfterLost(AnnotationAction.Undo(id = 2)))

            val lost = AnnotationNotice.Failed(StackError.AnswerLost)
            assertEquals(DeskState(notice = lost), viewModel.annotations.state.value)
        }

    @Test
    fun `two quick taps save one annotation`() =
        runTest {
            val viewModel = openPanel(screens)
            viewModel.annotations.handle(AnnotationAction.Add(start = NOW, end = null))
            repeat(2) { viewModel.annotations.handle(AnnotationAction.Save(DRAFT)) }
            settle()

            assertEquals(1, editor.annotations.size)
        }

    @Test
    fun `a failure after the user closed the form is a message`() =
        runTest {
            val viewModel = openPanel(screens)
            editor.error = StackError.Unreachable
            viewModel.annotations.handle(AnnotationAction.Add(start = NOW, end = null))
            viewModel.annotations.handle(AnnotationAction.Save(DRAFT))
            viewModel.annotations.handle(AnnotationAction.Close)
            settle()

            val failed = AnnotationNotice.Failed(StackError.Unreachable)
            assertEquals(DeskState(notice = failed), viewModel.annotations.state.value)
        }

    @Test
    fun `the success of an earlier form does not close the next one`() =
        runTest {
            val viewModel = openPanel(screens)
            val first = viewModel.saveAndClose()
            viewModel.saveNext()

            first.complete(Unit)
            settle()

            assertEquals(true, viewModel.form().isBusy)
            assertEquals(AnnotationNotice.Created(id = 1), viewModel.annotations.state.value.notice)
        }

    @Test
    fun `the failure of an earlier form does not let the user save the next one two times`() =
        runTest {
            val viewModel = openPanel(screens)
            editor.error = StackError.Unreachable
            val first = viewModel.saveAndClose()
            editor.error = null
            viewModel.saveNext()

            first.complete(Unit)
            settle()
            viewModel.send(AnnotationAction.Save(DRAFT))

            assertEquals(1, editor.annotations.size)
            assertEquals(null, viewModel.form().error)
            assertEquals(
                AnnotationNotice.Failed(StackError.Unreachable),
                viewModel.annotations.state.value.notice,
            )
        }

    @Test
    fun `an undo does not close a form that saves`() =
        runTest {
            editor.annotations[7] = DRAFT
            val viewModel = openPanel(screens)
            viewModel.saveNext()
            editor.beforeAnswer = {}

            viewModel.send(AnnotationAction.Undo(id = 7))

            assertEquals(true, viewModel.form().isBusy)
            assertEquals(AnnotationNotice.Deleted, viewModel.annotations.state.value.notice)
        }

    @Test
    fun `the form proposes the tags of Grafana`() =
        runTest {
            editor.knownTags = listOf("deploy")
            val viewModel = openPanel(screens)
            viewModel.send(AnnotationAction.Add(start = NOW, end = null))

            assertEquals(listOf("deploy"), viewModel.form().knownTags)
        }

    @Test
    fun `the user can change an own annotation`() =
        runTest {
            editor.annotations[1] = DRAFT
            val viewModel = openPanel(screens)
            viewModel.send(AnnotationAction.Show(listOf(OWN)), AnnotationAction.Edit(OWN))
            val form = viewModel.form()
            assertEquals(AnnotationDraft(text = OWN.text, tags = OWN.tags, start = OWN.start, end = null), form.draft)

            viewModel.send(AnnotationAction.Save(form.draft.copy(text = "New text")))

            assertEquals("New text", editor.annotations.getValue(1).text)
            assertEquals(DeskState(notice = AnnotationNotice.Changed), viewModel.annotations.state.value)
        }

    @Test
    fun `a deletion waits for the answer of the user`() =
        runTest {
            editor.annotations[1] = DRAFT
            val viewModel = openPanel(screens)
            viewModel.send(AnnotationAction.Show(listOf(OWN)), AnnotationAction.Delete)
            assertEquals("Nobody confirmed it", 1, editor.annotations.size)
            viewModel
                .send(AnnotationAction.AskDeletion(OWN), AnnotationAction.AskDeletion(null), AnnotationAction.Delete)
            assertEquals("The user said no", 1, editor.annotations.size)

            viewModel.send(AnnotationAction.AskDeletion(OWN), AnnotationAction.Delete)

            assertEquals(0, editor.annotations.size)
            assertEquals(DeskState(notice = AnnotationNotice.Deleted), viewModel.annotations.state.value)
        }

    @Test
    fun `a failed deletion keeps the details open`() =
        runTest {
            val viewModel = openPanel(screens)
            viewModel.send(AnnotationAction.Show(listOf(OWN)))
            viewModel.send(AnnotationAction.AskDeletion(OWN), AnnotationAction.Delete)

            val details = viewModel.details()
            assertEquals(StackError.NotFound, details.error)
            assertNull(details.asked)
        }

    @Test
    fun `only an own annotation of this dashboard can be changed`() =
        runTest {
            val notOwn =
                listOf(FOREIGN, OWN.copy(author = null), OWN.copy(dashboardUid = "other"), OWN.copy(id = null), FIRING)

            assertEquals(ShownEvent(OWN, isEditable = true, isDeletable = true), shown(OWN))
            assertEquals(notOwn.map { ShownEvent(it) }, notOwn.map { shown(it) })
        }

    @Test
    fun `the rights for a change come from Grafana`() =
        runTest {
            screens.serve(ANNOTATED.copy(annotationRights = AnnotationRights(isDeletingAllowed = true)))

            assertEquals(ShownEvent(OWN, isEditable = false, isDeletable = true), shown(OWN))
        }

    @Test
    fun `nobody is the author without a login`() =
        runTest {
            screens.sessions.setState(SAMPLE_PROFILE.id, SessionState.SignedOut)

            assertEquals(ShownEvent(OWN.copy(author = null)), shown(OWN.copy(author = null)))
        }

    @Test
    fun `a chart takes an annotation only if Grafana permits it and shows it`() =
        runTest {
            val panel =
                ANNOTATED.rows
                    .first()
                    .panels
                    .first()
            val hiddenByUser = ANNOTATED.copy(annotations = listOf(BUILT_IN.copy(isOn = false), DEPLOYMENTS))

            assertEquals(true, isAddingAllowed(ANNOTATED))
            assertEquals(false, isAddingAllowed(ANNOTATED.copy(annotationRights = AnnotationRights())))
            assertEquals(false, isAddingAllowed(hiddenByUser))
            assertEquals(false, isAddingAllowed(ANNOTATED.withPanel(panel.copy(id = null))))
        }

    @Test
    fun `nobody can add to a snapshot or change its annotations`() =
        runTest {
            screens.viewer.opened = Outcome.Success(OpenDashboard.Snapshot(snapshot(ANNOTATED)))
            val viewModel = openPanel(screens)
            viewModel.send(AnnotationAction.Show(listOf(OWN)))

            assertEquals(false, viewModel.content().isAddingAllowed)
            assertEquals(EventSheet.Details(listOf(ShownEvent(OWN))), viewModel.annotations.state.value.sheet)
        }

    @Test
    fun `the switch of the user counts for a new annotation`() =
        runTest {
            val dashboard = screens.dashboard()
            show(dashboard.state)
            dashboard.events.handle(EventAction.SwitchQuery(BUILT_IN.name, isOn = false))

            assertEquals(false, openPanel(screens).content().isAddingAllowed)
        }

    private fun Dashboard.withPanel(panel: Panel) = copy(rows = rows.map { it.copy(panels = listOf(panel)) })

    private fun TestScope.isAddingAllowed(dashboard: Dashboard): Boolean {
        val screens = ScreenEnvironment().apply { serve(dashboard) }
        return openPanel(screens).content().isAddingAllowed
    }

    private fun TestScope.shown(event: ChartEvent): ShownEvent {
        val viewModel = openPanel(screens)
        viewModel.send(AnnotationAction.Show(listOf(event)))
        return viewModel.details().events.single()
    }

    context(scope: TestScope)
    private fun FullScreenPanelViewModel.saveNext(): CompletableDeferred<Unit> {
        val answer = CompletableDeferred<Unit>()
        editor.beforeAnswer = answer::await
        send(AnnotationAction.Add(start = NOW, end = null), AnnotationAction.Save(DRAFT))
        return answer
    }

    context(scope: TestScope)
    private fun FullScreenPanelViewModel.saveAndClose(): CompletableDeferred<Unit> =
        saveNext().also { send(AnnotationAction.Close) }

    // How often the chart reads its events after an action whose answer gets lost.
    context(scope: TestScope)
    private fun FullScreenPanelViewModel.readsAfterLost(action: AnnotationAction): Int {
        val before = screens.viewer.eventRequests.size
        editor.error = StackError.AnswerLost
        send(action)
        editor.error = null
        return screens.viewer.eventRequests.size - before
    }

    private fun FullScreenPanelViewModel.content() = state.value as FullScreenPanelState.Content

    private fun FullScreenPanelViewModel.form() = checkNotNull(annotations.state.value.sheet) as EventSheet.Form

    private fun FullScreenPanelViewModel.details() = checkNotNull(annotations.state.value.sheet) as EventSheet.Details
}
