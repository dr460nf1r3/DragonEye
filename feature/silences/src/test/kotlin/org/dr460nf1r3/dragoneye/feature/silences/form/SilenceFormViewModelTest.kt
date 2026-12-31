package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.alerts.matches
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.feature.silences.DISK
import org.dr460nf1r3.dragoneye.feature.silences.EXPIRED
import org.dr460nf1r3.dragoneye.feature.silences.HOUR
import org.dr460nf1r3.dragoneye.feature.silences.NODES
import org.dr460nf1r3.dragoneye.feature.silences.NOW
import org.dr460nf1r3.dragoneye.feature.silences.PROFILE
import org.dr460nf1r3.dragoneye.feature.silences.SIGNED_IN
import org.dr460nf1r3.dragoneye.feature.silences.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.silences.alert
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.silence
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.startSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SilenceFormViewModelTest {
    @get:Rule
    val main = MainDispatcher(UnconfinedTestDispatcher())

    private val silences = FakeSilenceControl()
    private val screens = ScreenEnvironment(silences = silences)
    private val first = silence("first")

    @Test
    fun `only a new end keeps the silence and all that the form does not show`() {
        silences.silences += first
        val viewModel = edit("first")

        viewModel.endAfter(SilencePeriod.ONE_DAY)
        viewModel.save()

        assertEquals(listOf(first.copy(end = NOW + HOUR.multipliedBy(24))), silences.silences)
        assertEquals(first.id, viewModel.saved().change.saved)
    }

    @Test
    fun `new matchers make another silence, and the undo restores the first one`() {
        silences.silences += first
        val viewModel = edit("first")

        viewModel.type { copy(matchers = listOf(NODES)) }
        viewModel.save()
        assertEquals(listOf(NODES), active().matchers)
        viewModel.undo()

        assertEquals(first.matchers, active().matchers)
        assertEquals(SilenceFormState.Undone, viewModel.state.value)
    }

    @Test
    fun `a matcher for a missing label stays through a change and its undo`() {
        val matchers = listOf(DISK, LabelMatcher(name = "zone", value = ""))
        silences.silences += first.copy(matchers = matchers)
        val viewModel = edit("first")
        assertEquals(matchers, viewModel.editing().form.matchers)

        viewModel.type { copy(matchers = matchers + NODES) }
        viewModel.save()
        assertEquals(matchers + NODES, active().matchers)
        viewModel.undo()

        assertEquals(matchers, active().matchers)
    }

    @Test
    fun `an expired silence is copied for the user who opens it`() {
        silences.silences += EXPIRED
        val viewModel = edit("old")

        assertTrue(viewModel.editing().isNew)
        viewModel.save()

        val copy = active()
        assertEquals(EXPIRED.matchers to EXPIRED.comment, copy.matchers to copy.comment)
        assertEquals("Dragon" to NOW + HOUR, copy.creator to copy.end)
        assertEquals(2, silences.silences.size)
    }

    @Test
    fun `the form for an alert has a matcher for each label`() {
        screens.source.alerts += listOf(alert("DiskFull"), alert("CpuHot"))

        val viewModel = screens.form(SilenceFormKey(fingerprint = "DiskFull/node-1"))

        assertEquals(listOf(DISK, LabelMatcher(name = "instance", value = "node-1")), viewModel.editing().form.matchers)
        assertEquals(listOf("DiskFull/node-1"), viewModel.matched())
    }

    @Test
    fun `the form for an alert leaves out one with more labels until the user deletes this matcher`() {
        val alert = alert("DiskFull")
        val wider = alert.copy(fingerprint = Fingerprint("wider"), labels = alert.labels + ("zone" to "a"))
        screens.source.alerts += listOf(alert, wider)

        val viewModel = screens.form(SilenceFormKey(fingerprint = "DiskFull/node-1"))
        val first = viewModel.editing().form
        assertEquals(LabelMatcher(name = "zone", value = ""), first.matchers.last())
        assertEquals(listOf("DiskFull/node-1"), viewModel.matched())

        viewModel.type { copy(matchers = matchers.dropLast(1), comment = "New disk") }
        assertEquals(listOf("DiskFull/node-1", "wider"), viewModel.matched())
        viewModel.save()
        assertTrue(silences.saved.single().matches(wider))
    }

    @Test
    fun `an alert or a silence that is over has no form`() {
        listOf(SilenceFormKey(fingerprint = "gone"), SilenceFormKey(silence = "gone")).forEach { key ->
            assertEquals(SilenceFormState.Gone, screens.form(key).state.value)
        }
    }

    @Test
    fun `the count follows the matchers`() {
        screens.source.alerts +=
            listOf(alert("DiskFull"), alert("DiskFull", instance = "db-1"), alert("CpuHot", instance = "node-2"))
        val viewModel = screens.form()
        assertEquals(MatchedAlerts.NoMatchers, viewModel.editing().matched)

        viewModel.type { copy(matchers = listOf(NODES)) }
        assertEquals(listOf("DiskFull/node-1", "CpuHot/node-2"), viewModel.matched())
        viewModel.type { copy(matchers = listOf(NODES, DISK)) }
        assertEquals(listOf("DiskFull/node-1"), viewModel.matched())

        viewModel.type { copy(matchers = listOf(NODES.copy(value = "node("))) }
        assertEquals(MatchedAlerts.NoMatchers, viewModel.editing().matched)
        viewModel.type { copy(matchers = emptyList()) }
        assertEquals(MatchedAlerts.NoMatchers, viewModel.editing().matched)
    }

    @Test
    fun `each problem stops the save and goes away with its correction`() {
        val viewModel = screens.form()
        val valid = SilenceForm(matchers = listOf(DISK), end = NOW + HOUR, creator = "Dragon", comment = "Disk swap")
        val wrong =
            mapOf(
                SilenceProblem.INVALID_MATCHER to valid.copy(matchers = listOf(NODES.copy(value = "node("))),
                SilenceProblem.MATCHES_EVERYTHING to valid.copy(matchers = listOf(NODES.copy(value = ".*"))),
                SilenceProblem.ENDS_TOO_EARLY to valid.copy(end = NOW),
                SilenceProblem.NO_COMMENT to valid.copy(comment = " "),
                SilenceProblem.NO_CREATOR to valid.copy(creator = ""),
            )

        wrong.forEach { (problem, form) ->
            viewModel.change(form)
            assertEquals(emptySet<SilenceProblem>(), viewModel.editing().problems)
            viewModel.save()
            assertEquals(setOf(problem), viewModel.editing().problems)
            viewModel.change(valid)
        }

        assertEquals(0, silences.saved.size)
    }

    @Test
    fun `many alerts need a confirmation`() {
        screens.source.alerts += List(11) { alert("DiskFull", instance = "node-$it") }
        val viewModel = filled()

        viewModel.save()
        assertEquals(11, viewModel.editing().question?.alerts)
        viewModel.cancel()
        assertEquals(null to 0, viewModel.editing().question to silences.saved.size)

        viewModel.save()
        viewModel.confirm()
        assertEquals(1, silences.saved.size)
        assertEquals(NOW + HOUR, viewModel.saved().end)
        assertEquals("the app lock is off", 0, screens.unlock.requests)
    }

    @Test
    fun `with the app lock on, a refused unlock keeps the form and says why`() {
        screens.source.alerts += List(11) { alert("DiskFull", instance = "node-$it") }
        screens.appLock.enabled.value = true
        screens.unlock.result = UnlockResult.Dismissed
        val viewModel = filled()
        val before = viewModel.editing()

        viewModel.save()
        viewModel.confirm()
        val question = Submission.NeedsConfirmation(alerts = 11, refusal = UnlockResult.Dismissed)
        assertEquals(before.copy(question = question), viewModel.editing())
        assertEquals(0, silences.saved.size)

        screens.unlock.result = UnlockResult.Unlocked
        viewModel.confirm()
        assertEquals("Disk swap", silences.saved.single().comment)
    }

    @Test
    fun `with the app lock on, a silence of few alerts needs no unlock`() {
        screens.source.alerts += List(10) { alert("DiskFull", instance = "node-$it") }
        screens.appLock.enabled.value = true

        filled().save()

        assertEquals(1 to 0, silences.saved.size to screens.unlock.requests)
    }

    @Test
    fun `a refused save keeps the text`() {
        val viewModel = filled()
        silences.error = StackError.Forbidden(null)

        viewModel.save()
        assertEquals(StackError.Forbidden(null), viewModel.editing().error)
        silences.error = null
        viewModel.save()

        assertEquals("Disk swap", silences.saved.single().comment)
    }

    @Test
    fun `a refused undo can be repeated`() {
        val viewModel = filled()
        viewModel.save()
        silences.error = StackError.Unreachable

        viewModel.undo()
        assertEquals(StackError.Unreachable, viewModel.saved().error)
        silences.error = null
        viewModel.undo()

        assertEquals(listOf(SilenceState.EXPIRED), silences.silences.map { it.state })
    }

    @Test
    fun `the text survives the end of the process`() {
        silences.silences += first
        val saved = SavedStateHandle()
        edit("first", saved).apply {
            type { copy(comment = "Longer than expected", matchers = listOf(NODES)) }
            endAfter(SilencePeriod.ONE_DAY)
        }

        val form = edit("first", saved).editing().form

        assertEquals("Longer than expected" to listOf(NODES), form.comment to form.matchers)
        assertEquals(24 * 60, form.minutes)
    }

    @Test
    fun `a saved text does not come back after the end of the process`() {
        silences.silences += first
        val saved = SavedStateHandle()
        edit("first", saved).apply { type { copy(comment = "Longer") } }.save()
        silences.silences.replaceAll { it.copy(comment = "Changed in karma") }

        assertEquals("Changed in karma", edit("first", saved).editing().form.comment)
    }

    @Test
    fun `the form opens after the login`() {
        screens.sessions.setState(PROFILE.id, SessionState.SignedOut)
        val viewModel = screens.form()
        assertEquals(SilenceFormState.Failed(StackError.SignedOut), viewModel.state.value)

        screens.sessions.setState(PROFILE.id, SIGNED_IN)

        assertEquals("Dragon", viewModel.editing().form.creator)
    }

    @Test
    fun `another user gets neither the silence nor its undo`() {
        screens.sessions.startSession(PROFILE.id, "dragon")
        val open = filled()
        val saved = filled().apply { save() }
        val before = silences.silences.toList()

        screens.sessions.startSession(PROFILE.id, "kim")
        open.save()
        saved.undo()

        assertEquals(before, silences.silences)
    }

    @Test
    fun `a second attempt counts the alerts without a loss of the text`() {
        screens.source.error = StackError.Unreachable
        val viewModel = filled()
        assertEquals(MatchedAlerts.Failed(StackError.Unreachable), viewModel.editing().matched)

        screens.source.error = null
        screens.source.alerts += alert("DiskFull")
        viewModel.retry()

        assertEquals(
            listOf("DiskFull/node-1") to " Disk swap ",
            viewModel.matched() to viewModel.editing().form.comment,
        )
    }

    @Test
    fun `the list loads again after a save`() =
        runTest {
            val before = screens.actions.changes.value

            filled().save()

            assertTrue(screens.actions.changes.value > before)
        }

    private fun edit(
        id: String,
        saved: SavedStateHandle = SavedStateHandle(),
    ) = screens.form(SilenceFormKey(silence = id), saved)

    private fun filled() = screens.form().apply { type { copy(matchers = listOf(DISK), comment = " Disk swap ") } }

    private fun active() = silences.silences.single { it.state == SilenceState.ACTIVE }

    private fun SilenceFormViewModel.type(edit: SilenceForm.() -> SilenceForm) = change(editing().form.edit())

    private fun SilenceFormViewModel.editing() = state.value as SilenceFormState.Editing

    private fun SilenceFormViewModel.saved() = state.value as SilenceFormState.Saved

    private fun SilenceFormViewModel.matched() =
        (editing().matched as MatchedAlerts.Found).alerts.map { it.fingerprint.value }
}
