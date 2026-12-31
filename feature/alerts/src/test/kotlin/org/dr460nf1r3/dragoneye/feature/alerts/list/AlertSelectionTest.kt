package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.alerts.matches
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.SilenceRules
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.alerts.AlertBench
import org.dr460nf1r3.dragoneye.feature.alerts.NOW
import org.dr460nf1r3.dragoneye.feature.alerts.PROFILE
import org.dr460nf1r3.dragoneye.feature.alerts.SIGNED_IN
import org.dr460nf1r3.dragoneye.feature.alerts.WORK
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionNotice
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.feature.alerts.action.SilenceEnd
import org.dr460nf1r3.dragoneye.feature.alerts.action.start
import org.dr460nf1r3.dragoneye.feature.alerts.alert
import org.dr460nf1r3.dragoneye.feature.alerts.rowKey
import org.dr460nf1r3.dragoneye.feature.alerts.settle
import org.dr460nf1r3.dragoneye.feature.alerts.show
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Duration

class AlertSelectionTest {
    @get:Rule
    val main = MainDispatcher()

    private val web = List(3) { alert(instance = "web-$it") }
    private val disk =
        alert(name = "DiskFull", instance = "db-1", severity = null).run { copy(labels = labels - "job") }
    private val strictWork =
        WORK.copy(silenceRules = SilenceRules(acknowledgementMinutes = 5, confirmationLimit = 1))
    private val bench = AlertBench(*web.toTypedArray(), disk, others = listOf(strictWork))
    private val work = bench.serverOf(strictWork)

    @Before
    fun fireAtWork() {
        work.source.alerts += web.take(2)
        bench.sessions.setState(WORK.id, SIGNED_IN)
    }

    @Test
    fun `each selected alert gets its own silence with all of its labels, and no other alert has one`() =
        runTest {
            val viewModel = open()
            viewModel.select(keysOf(PROFILE, web[0], disk))
            settle()

            acknowledge(viewModel)

            assertEquals(listOf(web[0].labels, disk.labels), bench.silences.saved.map { it.matchers.values() })
            assertEquals(0, work.silences.saved.size)
            assertEquals(2, viewModel.ended().alerts)
            assertEquals("the end of the selection", emptySet<String>(), viewModel.content().selection)
        }

    @Test
    fun `one question is for the alerts of all profiles, and one undo takes back all silences`() =
        runTest {
            val viewModel = open()
            viewModel.select(keysOf(PROFILE, web[0]) + keysOf(WORK, web[0], web[1]))
            settle()

            acknowledge(viewModel)
            val question = checkNotNull(viewModel.actions.value.question)
            assertEquals(3, question.submission.alerts)
            assertEquals(0, bench.silences.saved.size + work.silences.saved.size)

            viewModel.handle(question.confirm)
            settle()
            assertNull(viewModel.actions.value.question)
            assertEquals(listOf(1, 2), listOf(bench.silences.saved.size, work.silences.saved.size))
            assertEquals("the rules of its profile", NOW + Duration.ofMinutes(5), work.silences.saved[0].end)

            takeBack(viewModel)
            assertEquals(ActionNotice.Undone, viewModel.actions.value.notice)
            assertEquals(setOf(SilenceState.EXPIRED), (bench.silences.silences + work.silences.silences).states())
        }

    @Test
    fun `the alerts whose write failed stay selected, and the undo is for the other ones`() =
        runTest {
            val viewModel = open()
            val failing = keysOf(WORK, web[0])
            viewModel.select(keysOf(PROFILE, web[0], web[1]) + failing)
            settle()
            work.silences.error = StackError.Forbidden("Viewer")

            acknowledge(viewModel)

            assertEquals(listOf(2, 1), viewModel.ended().run { listOf(placed.size, failed.size) })
            assertEquals(failing, viewModel.content().selection)

            takeBack(viewModel)
            assertEquals(setOf(SilenceState.EXPIRED), bench.silences.silences.states())
        }

    @Test
    fun `an undo that fails for one server can run again for what is left`() =
        runTest {
            val viewModel = open()
            viewModel.select(keysOf(PROFILE, web[0]) + keysOf(WORK, web[0]))
            settle()
            acknowledge(viewModel)
            work.silences.expireError = StackError.Unreachable

            takeBack(viewModel)
            assertEquals(1, checkNotNull(viewModel.actions.value.notice as? ActionNotice.UndoEachFailed).left.size)

            work.silences.expireError = null
            takeBack(viewModel)
            assertEquals(ActionNotice.Undone, viewModel.actions.value.notice)
            assertEquals(setOf(SilenceState.EXPIRED), work.silences.silences.states())
        }

    @Test
    fun `an alert that ends leaves the selection, also if it fires again`() =
        runTest {
            val viewModel = open()
            viewModel.select(keysOf(PROFILE, web[0], web[1]))
            settle()

            bench.source.alerts -= web[0]
            refresh(viewModel)
            assertEquals(keysOf(PROFILE, web[1]), viewModel.content().selection)

            bench.source.alerts += web[0]
            refresh(viewModel)
            assertEquals(keysOf(PROFILE, web[1]), viewModel.content().selection)
        }

    @Test
    fun `an alert that a filter hides leaves the selection`() =
        runTest {
            val viewModel = open()
            viewModel.select(keysOf(PROFILE, web[0], disk))
            settle()

            viewModel.choose(ListChoice().withSeverity(AlertSeverity.CRITICAL))
            settle()
            viewModel.choose(ListChoice())
            settle()

            assertEquals(keysOf(PROFILE, web[0]), viewModel.content().selection)
        }

    @Test
    fun `the selection survives the end of the process, also of a server that does not answer at once`() =
        runTest {
            val saved = SavedStateHandle()
            val both = keysOf(PROFILE, web[0]) + keysOf(WORK, web[0])
            open(saved).select(both)
            settle()
            bench.store.deleteAll(WORK.id)
            work.source.error = StackError.Unreachable

            val viewModel = open(saved)
            assertEquals(keysOf(PROFILE, web[0]), viewModel.content().selection)

            work.source.error = null
            refresh(viewModel)
            assertEquals(both, viewModel.content().selection)
        }

    @Test
    fun `one sheet is for all selected alerts, and all silences have its end and its comment`() =
        runTest {
            val viewModel = open()
            viewModel.select(keysOf(PROFILE, web[0], disk) + keysOf(WORK, web[0]))
            settle()

            viewModel.handle(ActionEvent.ChooseSilenceOfEach(viewModel.content().selected))
            settle()
            val choice = checkNotNull(viewModel.actions.value.choice)
            assertEquals(3, choice.matched)

            val end = NOW + Duration.ofHours(3)
            viewModel.handle(choice.start(SilenceEnd.At(end), "New disk"))
            settle()
            val drafts = bench.silences.saved + work.silences.saved
            assertEquals(List(3) { end to "New disk" }, drafts.map { it.end to it.comment })
        }

    @Test
    fun `an end that passed while the sheet was open saves nothing and keeps the selection`() =
        runTest {
            val viewModel = open()
            viewModel.select(keysOf(PROFILE, web[0]))
            settle()

            val late = AlertAction.SilenceAlerts(alerts = listOf(web[0]), end = SilenceEnd.At(NOW), comment = "")
            viewModel.handle(ActionEvent.StartEach(listOf(PROFILE.id to late)))
            settle()

            assertEquals(ActionNotice.Refused(ActionNotice.Reason.ENDS_TOO_EARLY), viewModel.actions.value.notice)
            assertEquals(keysOf(PROFILE, web[0]), viewModel.content().selection)
            assertEquals(0, bench.silences.saved.size)
        }

    @Test
    fun `an alert with the labels of a selected one and more stays active, also if a filter hides it`() =
        runTest {
            val wider = listOf("pod" to "a", "zone" to "b").map { web[0].with(it) }
            bench.source.alerts += listOf(wider.first().copy(state = AlertState.INHIBITED), wider.last())
            work.source.alerts += wider
            val viewModel = open()
            viewModel.choose(ListChoice().withState(StateChoice.ACTIVE))
            viewModel.select(keysOf(PROFILE, web[0]) + keysOf(WORK, web[0]))
            settle()

            viewModel.handle(ActionEvent.ChooseSilenceOfEach(viewModel.content().selected))
            settle()
            assertEquals(
                2,
                viewModel.actions.value.choice
                    ?.matched,
            )

            acknowledge(viewModel)
            assertNull("the limit of one alert is kept", viewModel.actions.value.question)
            assertEquals(2, viewModel.ended().alerts)
            val drafts = bench.silences.saved + work.silences.saved
            assertEquals(List(2) { listOf(web[0]) }, drafts.map { (wider + web[0]).filter(it::matches) })
        }

    @Test
    fun `an alert with more labels that is selected too needs no exclusion`() =
        runTest {
            val wider = web[0].with("pod" to "a")
            bench.source.alerts += wider
            val viewModel = open()
            viewModel.select(keysOf(PROFILE, web[0], wider))
            settle()

            acknowledge(viewModel)

            assertEquals(listOf(web[0].labels, wider.labels), bench.silences.saved.map { it.matchers.values() })
        }

    @Test
    fun `an alert that started after the last refresh is left out, and the question has the current number`() =
        runTest {
            val viewModel = open()
            viewModel.select(keysOf(WORK, web[0], web[1]))
            settle()
            val wider = web[0].with("pod" to "a")
            val twin = web[1].copy(fingerprint = Fingerprint("twin"))
            work.source.alerts += listOf(wider, twin)

            acknowledge(viewModel)
            val question = checkNotNull(viewModel.actions.value.question)
            assertEquals(3, question.submission.alerts)

            viewModel.handle(question.confirm)
            settle()
            assertEquals(3, viewModel.ended().alerts)
            val silenced = work.source.alerts.filter { alert -> work.silences.saved.any { it.matches(alert) } }
            assertEquals(listOf(web[0], web[1], twin), silenced)
        }

    @Test
    fun `without a list from one server only its alerts fail and stay selected, and the next try compares`() =
        runTest {
            val viewModel = open()
            val failing = keysOf(WORK, web[0])
            viewModel.select(keysOf(PROFILE, web[0]) + failing)
            settle()
            work.source.error = StackError.Unreachable

            acknowledge(viewModel)

            assertEquals(listOf(StackError.Unreachable), viewModel.ended().failed.map { it.error })
            assertEquals(listOf(1, 0), listOf(bench.silences.saved.size, work.silences.saved.size))
            assertEquals(failing, viewModel.content().selection)

            work.source.error = null
            val wider = web[0].with("pod" to "a")
            work.source.alerts += wider
            acknowledge(viewModel)
            assertEquals(listOf(web[0]), listOf(web[0], wider).filter(work.silences.saved.single()::matches))
        }

    private fun Alert.with(label: Pair<String, String>) =
        copy(fingerprint = Fingerprint("${fingerprint.value}-${label.first}"), labels = labels + label)

    private fun TestScope.open(saved: SavedStateHandle = SavedStateHandle()) = bench.list(saved).also { show(it.state) }

    private fun TestScope.refresh(viewModel: AlertListViewModel) {
        viewModel.refresh()
        settle()
    }

    private fun TestScope.acknowledge(viewModel: AlertListViewModel) {
        val actions = viewModel.content().selected.map { it.profile to AlertAction.Acknowledge(it.alerts) }
        viewModel.handle(ActionEvent.StartEach(actions))
        settle()
    }

    private fun TestScope.takeBack(viewModel: AlertListViewModel) {
        viewModel.handle(ActionEvent.TakeBack(checkNotNull(viewModel.actions.value.notice)))
        settle()
    }

    private fun AlertListViewModel.content() = state.value as AlertListState.Content

    private fun AlertListViewModel.ended() = checkNotNull(actions.value.notice as? ActionNotice.DoneEach)

    private fun keysOf(
        profile: Profile,
        vararg alerts: Alert,
    ): Set<String> = alerts.mapTo(mutableSetOf()) { profile.id.rowKey(it.fingerprint) }

    private fun List<LabelMatcher>.values() = associate { it.name to it.value }

    private fun List<Silence>.states() = mapTo(mutableSetOf()) { it.state }
}
