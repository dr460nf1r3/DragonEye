package org.dr460nf1r3.dragoneye.feature.silences.action

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.FormOrigin
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.ui.navigation.Prefill
import org.dr460nf1r3.dragoneye.feature.silences.DISK
import org.dr460nf1r3.dragoneye.feature.silences.NODES
import org.dr460nf1r3.dragoneye.feature.silences.PROFILE
import org.dr460nf1r3.dragoneye.feature.silences.ReplacingControl
import org.dr460nf1r3.dragoneye.feature.silences.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.silences.SlowControl
import org.dr460nf1r3.dragoneye.feature.silences.alert
import org.dr460nf1r3.dragoneye.feature.silences.form.SilenceFormState
import org.dr460nf1r3.dragoneye.feature.silences.form.SilenceFormViewModel
import org.dr460nf1r3.dragoneye.feature.silences.list.SilenceListViewModel
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem.Reason.Failed
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem.Reason.Unconfirmed
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem.Write
import org.dr460nf1r3.dragoneye.feature.silences.silence
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrefilledWrites.End
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.startSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The user closes the list or the form before the server answers. */
@RunWith(RobolectricTestRunner::class)
class ClosedScreenTest {
    @get:Rule
    val main = MainDispatcher(UnconfinedTestDispatcher())

    private val silences = FakeSilenceControl()
    private val server = SlowControl(ReplacingControl(silences))
    private val screens = ScreenEnvironment(silences = silences, server = server)
    private val first = silence("first")

    @Before
    fun signIn() {
        silences.silences += first
        screens.sessions.startSession(PROFILE.id, "dragon")
    }

    @Test
    fun `each write without an answer is told after the end of its screen`() =
        runTest {
            val saved = form().apply { save() }
            server.answer()
            silences.areAnswersLost = true
            val writes =
                mapOf<Write, () -> ViewModel>(
                    Write.SAVE to { form().apply { save() } },
                    Write.EXTEND to { list().apply { extend(first, SilencePeriod.ONE_HOUR) } },
                    Write.END to { list().apply { expire(first) } },
                    Write.UNDO to { saved.apply { undo() } },
                )

            writes.forEach { (write, start) ->
                start().close()
                assertNull("$write has no end yet", problem())
                server.answer()

                val told = checkNotNull(problem()) { "$write is not told" }
                assertEquals(write to Failed(StackError.AnswerLost), told.write to told.reason)
                screens.problems.close(told)
                assertNull(problem())
            }
        }

    @Test
    fun `the place of the values learns the end of a save after the form is closed`() =
        runTest {
            val origin = FormOrigin("card")
            val values = SilenceFormKey.Values(matchers = listOf(DISK), minutes = 60, comment = "Disk swap")
            val ends =
                mapOf<() -> Unit, End>(
                    {} to End(origin, isSaved = true),
                    { silences.error = StackError.Unreachable } to End(origin, error = StackError.Unreachable),
                    {
                        silences.error = null
                        silences.areAnswersLost = true
                    } to End(origin, error = StackError.AnswerLost),
                )

            ends.forEach { (prepare, end) ->
                prepare()
                screens.prefilled.ends.clear()
                screens.form(SilenceFormKey(prefill = Prefill(values, origin))).apply { save() }.close()
                assertEquals("$end is too early", emptyList<End>(), screens.prefilled.ends)

                server.answer()

                assertEquals(listOf(end), screens.prefilled.ends)
            }
        }

    @Test
    fun `a silence that needs a confirmation is told as not saved`() =
        runTest {
            val screen = form(matcher = NODES)
            screens.source.alerts += List(11) { alert("DiskFull", instance = "node-$it") }
            screens.appLock.enabled.value = true
            val prompt = CompletableDeferred<UnlockResult>()
            screens.unlock.wait = prompt
            screen.save()
            screen.confirm()

            screen.close()
            prompt.complete(UnlockResult.Dismissed)

            assertEquals(Unconfirmed(alerts = 11), problem()?.reason)
        }

    @Test
    fun `the list loads again after the late end of a save, and nothing else is told`() =
        runTest {
            val screen = form().apply { save() }
            val before = screens.actions.changes.value

            screen.close()
            server.answer()

            assertTrue(screens.actions.changes.value > before)
            assertNull(problem())
        }

    @Test
    fun `an undo of two writes ends the new silence after the end of the screen`() =
        runTest {
            val screen = formWithUndoOfTwoWrites()
            screen.undo()

            screen.close()
            repeat(2) { server.answer() }

            assertEquals(listOf(DISK), active().single().matchers)
        }

    @Test
    fun `an open screen shows its problem itself`() =
        runTest {
            silences.error = StackError.Unreachable
            server.answer()

            val screen = form().apply { save() }

            assertEquals(StackError.Unreachable, (screen.state.value as SilenceFormState.Editing).error)
            assertNull(problem())
        }

    @Test
    fun `the next user of the profile neither continues the write nor learns of it`() =
        runTest {
            val screen = formWithUndoOfTwoWrites()
            screen.undo()
            screen.close()

            screens.sessions.startSession(PROFILE.id, "kim")
            repeat(2) { server.answer() }

            assertEquals("the second write was not sent", 2, active().size)
            assertNull(problem())
        }

    @Test
    fun `the next user does not see a problem of the user before`() =
        runTest {
            silences.error = StackError.Unreachable
            list().apply { expire(first) }.close()
            server.answer()
            assertEquals(Write.END, problem()?.write)

            screens.sessions.setState(PROFILE.id, SessionState.SignedOut)
            assertNull(problem())
            screens.sessions.startSession(PROFILE.id, "kim")
            assertNull(problem())
        }

    @Test
    fun `a write of a profile goes on after the change to another one`() =
        runTest {
            val screen = formWithUndoOfTwoWrites()
            screen.undo()
            silences.expireError = StackError.Unreachable

            val other = PROFILE.copy(id = ProfileId("work"))
            screens.profiles.save(other)
            screens.profiles.activate(other.id)
            screen.close()
            repeat(2) { server.answer() }

            assertEquals(PROFILE.id to Write.UNDO, problem()?.run { profile.id to write })
        }

    private suspend fun problem() = screens.problems.first.first()

    private fun active() = silences.silences.filter { it.state == SilenceState.ACTIVE }

    private fun list(): SilenceListViewModel = screens.list()

    private fun form(matcher: LabelMatcher = DISK): SilenceFormViewModel =
        screens.form().apply {
            val editing = state.value as SilenceFormState.Editing
            change(editing.form.copy(matchers = listOf(matcher), comment = "Disk swap"))
        }

    private fun formWithUndoOfTwoWrites(): SilenceFormViewModel {
        val screen = screens.form(SilenceFormKey(silence = "first"))
        screen.change((screen.state.value as SilenceFormState.Editing).form.copy(matchers = listOf(NODES)))
        screen.save()
        server.answer()
        return screen
    }

    private fun ViewModel.close() {
        val store = ViewModelStore()
        store.put("screen", this)
        store.clear()
    }
}
