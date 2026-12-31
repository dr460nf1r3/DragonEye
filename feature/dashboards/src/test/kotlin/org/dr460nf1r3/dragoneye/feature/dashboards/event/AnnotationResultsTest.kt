package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.model.FormOrigin
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.navigation.Prefill
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.AnnotationContent
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrefilledWrites.End
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private val ORIGIN = FormOrigin("card")
private val DRAFT = AnnotationDraft(text = "Restarted", tags = listOf("deploy"), start = NOW, end = null)

class AnnotationResultsTest {
    @get:Rule
    val main = MainDispatcher()

    private val screens = ScreenEnvironment().apply { serve(ANNOTATED) }
    private val editor = screens.editor

    @Test
    fun `a change ends after the chart is closed, and the dashboard tells its result and reads it`() =
        runTest {
            editor.annotations += mapOf(1L to DRAFT, 2L to DRAFT)
            val changes =
                mapOf(
                    listOf(AnnotationAction.Add(start = NOW, end = null), AnnotationAction.Save(DRAFT)) to
                        AnnotationNotice.Created(id = 1),
                    listOf(
                        AnnotationAction.Show(listOf(OWN)),
                        AnnotationAction.AskDeletion(OWN),
                        AnnotationAction.Delete,
                    ) to AnnotationNotice.Deleted,
                    listOf(AnnotationAction.Undo(id = 2)) to AnnotationNotice.Deleted,
                )
            val dashboard = screens.dashboard()
            show(dashboard.state)
            dashboard.events.measure(400)

            changes.forEach { (actions, notice) ->
                val (reads, answer) = leaveDuring(actions)
                assertEquals("$actions", null, dashboard.annotationResults.notice.value)
                answer.complete(Unit)
                settle()

                assertEquals("$actions", notice, dashboard.annotationResults.notice.value)
                assertEquals("$actions", reads + 1, screens.viewer.eventRequests.size)
                dashboard.annotationResults.consume()
            }
        }

    @Test
    fun `a failure after the chart is closed is a message of the dashboard`() =
        runTest {
            val dashboard = screens.dashboard()
            show(dashboard.state)
            editor.error = StackError.Unreachable
            val (_, answer) =
                leaveDuring(listOf(AnnotationAction.Add(start = NOW, end = null), AnnotationAction.Save(DRAFT)))
            answer.complete(Unit)
            settle()

            assertEquals(
                AnnotationNotice.Failed(StackError.Unreachable),
                dashboard.annotationResults.notice.value,
            )
        }

    @Test
    fun `the place of the values learns the end of a save after the chart is closed`() =
        runTest {
            val fill = AnnotationAction.Fill(Prefill(AnnotationContent(DRAFT), ORIGIN))
            val ends =
                mapOf(
                    null to End(ORIGIN, isSaved = true),
                    StackError.Unreachable to End(ORIGIN, error = StackError.Unreachable),
                    StackError.AnswerLost to End(ORIGIN, error = StackError.AnswerLost),
                )

            ends.forEach { (error, end) ->
                editor.error = error
                screens.prefilled.ends.clear()
                val (_, answer) = leaveDuring(listOf(fill, AnnotationAction.Save(DRAFT)))
                assertEquals("$end", emptyList<End>(), screens.prefilled.ends)

                answer.complete(Unit)
                settle()

                assertEquals(listOf(end), screens.prefilled.ends)
            }
        }

    // Android clears the view model when the user goes back. The number is that of the reads until then.
    private fun TestScope.leaveDuring(actions: List<AnnotationAction>): Pair<Int, CompletableDeferred<Unit>> {
        val answer = CompletableDeferred<Unit>()
        editor.beforeAnswer = answer::await
        val viewModel = openPanel(screens)
        viewModel.send(*actions.toTypedArray())
        ViewModelStore().apply { put("panel", viewModel) }.clear()
        settle()
        return screens.viewer.eventRequests.size to answer
    }
}
