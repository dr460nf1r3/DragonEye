package org.dr460nf1r3.dragoneye.feature.silences.list

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.alerts.kept.KEPT_SILENCES
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.silences.EXPIRED
import org.dr460nf1r3.dragoneye.feature.silences.HOUR
import org.dr460nf1r3.dragoneye.feature.silences.NOW
import org.dr460nf1r3.dragoneye.feature.silences.PROFILE
import org.dr460nf1r3.dragoneye.feature.silences.SIGNED_IN
import org.dr460nf1r3.dragoneye.feature.silences.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.silences.alert
import org.dr460nf1r3.dragoneye.feature.silences.navigation.ShownSilences
import org.dr460nf1r3.dragoneye.feature.silences.silence
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.signedInAs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class SilenceListViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val screens = ScreenEnvironment()
    private val silences get() = screens.silences
    private val first = silence("first")

    @Test
    fun `the next end and the next start are first, and expired silences are last`() =
        runTest {
            silences.silences +=
                listOf(
                    EXPIRED,
                    silence("older", SilenceState.EXPIRED, end = NOW - HOUR.multipliedBy(2)),
                    silence("later", SilenceState.PENDING, start = NOW + HOUR.multipliedBy(3)),
                    silence("soon", SilenceState.PENDING, start = NOW + HOUR),
                    silence("long", end = NOW + HOUR.multipliedBy(9)),
                    first,
                )

            val sections = open().content().sections

            val expected =
                listOf(
                    SilenceState.ACTIVE to listOf("first", "long"),
                    SilenceState.PENDING to listOf("soon", "later"),
                    SilenceState.EXPIRED to listOf("old", "older"),
                )
            assertEquals(expected, sections.map { section -> section.state to section.silences.map { it.id.value } })
        }

    @Test
    fun `the app gets only the number of the active silences`() =
        runTest {
            silences.silences += listOf(EXPIRED, first, silence("soon", SilenceState.PENDING, start = NOW + HOUR))

            assertEquals(ShownSilences(active = 1), open().state.value.shown())
        }

    @Test
    fun `an extension moves the end, and the undo moves it back`() =
        runTest {
            silences.silences += first
            val viewModel = open()

            viewModel.extend(first, SilencePeriod.FOUR_HOURS)
            runCurrent()
            assertEquals(listOf(NOW + HOUR.multipliedBy(5)), viewModel.shown().map { it.end })
            viewModel.undo()
            runCurrent()

            assertEquals(listOf(first), viewModel.shown())
            assertNull(viewModel.content().notice)
        }

    @Test
    fun `two fast taps extend the silence once`() =
        runTest {
            silences.silences += first
            val viewModel = open()

            repeat(2) { viewModel.extend(first, SilencePeriod.ONE_HOUR) }
            runCurrent()

            assertEquals(1, silences.saved.size)
        }

    @Test
    fun `an expired silence starts again as a new one`() =
        runTest {
            silences.silences += EXPIRED
            val viewModel = open()

            viewModel.extend(EXPIRED, SilencePeriod.ONE_HOUR)
            runCurrent()

            assertEquals(listOf(null to NOW + HOUR), silences.saved.map { it.id to it.end })
            assertEquals(EXPIRED.id, viewModel.shown().last().id)
        }

    @Test
    fun `an ended silence comes back with the undo`() =
        runTest {
            silences.silences += first
            val viewModel = open()

            viewModel.expire(first)
            runCurrent()
            assertEquals(listOf(SilenceState.EXPIRED), viewModel.shown().map { it.state })
            viewModel.undo()
            runCurrent()

            val restored = viewModel.shown().first()
            assertEquals(
                Triple(first.matchers, first.end, first.creator),
                restored.run { Triple(matchers, end, creator) },
            )
        }

    @Test
    fun `an extension over many alerts waits for the confirmation`() =
        runTest {
            silences.silences += first
            screens.source.alerts += List(11) { alert("DiskFull", instance = "node-$it") }
            val viewModel = open()

            viewModel.extend(first, SilencePeriod.ONE_HOUR)
            runCurrent()
            assertEquals(11, viewModel.submission()?.alerts)
            viewModel.cancel()
            runCurrent()
            assertNull(viewModel.content().question)
            assertEquals(listOf(first), viewModel.shown())

            viewModel.extend(first, SilencePeriod.ONE_HOUR)
            runCurrent()
            viewModel.confirm()
            runCurrent()
            assertEquals(listOf(NOW + HOUR.multipliedBy(2)), viewModel.shown().map { it.end })
            assertNull(viewModel.content().question)
        }

    @Test
    fun `with the app lock on, an extension over many alerts waits for the unlock`() =
        runTest {
            silences.silences += first
            screens.source.alerts += List(11) { alert("DiskFull", instance = "node-$it") }
            screens.appLock.enabled.value = true
            screens.unlock.result = UnlockResult.Dismissed
            val viewModel = open()
            viewModel.extend(first, SilencePeriod.ONE_HOUR)
            runCurrent()

            viewModel.confirm()
            runCurrent()
            assertEquals(UnlockResult.Dismissed, viewModel.submission()?.refusal)
            assertEquals(listOf(first), viewModel.shown())

            screens.unlock.result = UnlockResult.Unlocked
            viewModel.confirm()
            runCurrent()
            assertEquals(listOf(NOW + HOUR.multipliedBy(2)), viewModel.shown().map { it.end })
        }

    @Test
    fun `a viewer gets the reason and keeps the list`() =
        runTest {
            silences.silences += first
            val viewModel = open()
            silences.error = StackError.Forbidden(null)

            viewModel.expire(first)
            runCurrent()

            val notice = SilenceNotice.Failed(StackError.Forbidden(null), RefusedChange.End(first))
            assertEquals(notice, viewModel.content().notice)
            assertEquals(listOf(first), viewModel.shown())
        }

    @Test
    fun `after a lost answer the list shows what the server has`() =
        runTest {
            silences.silences += first
            val viewModel = open()
            silences.areAnswersLost = true

            viewModel.expire(first)
            runCurrent()

            val notice = SilenceNotice.Failed(StackError.AnswerLost, RefusedChange.End(first))
            assertEquals(notice, viewModel.content().notice)
            assertEquals(listOf(SilenceState.EXPIRED), viewModel.shown().map { it.state })
        }

    @Test
    fun `a silence from another place is in the list at once`() =
        runTest {
            val viewModel = open()
            silences.silences += first

            screens.changes.add()
            runCurrent()

            assertEquals(listOf(first), viewModel.shown())
        }

    @Test
    fun `a failed refresh keeps the list and shows the error`() =
        runTest {
            silences.silences += first
            val viewModel = open()
            silences.error = StackError.Unreachable

            viewModel.refresh()
            runCurrent()

            assertEquals(StackError.Unreachable, viewModel.content().problem)
            assertEquals(listOf(first), viewModel.shown())
        }

    @Test
    fun `without a server the kept silences have their state from the clock`() =
        runTest {
            val readAt = NOW - HOUR.multipliedBy(4)
            val kept =
                listOf(
                    silence("over", start = readAt, end = NOW - HOUR),
                    silence("started", SilenceState.PENDING, start = NOW - HOUR),
                    silence("later", SilenceState.PENDING, start = NOW + HOUR),
                    EXPIRED,
                )
            screens.store.write(PROFILE, KeptEntry(KEPT_SILENCES, "alertmanager", Dated(kept, readAt)))
            silences.error = StackError.Unreachable
            val content = open().content()

            val expected =
                listOf(
                    SilenceState.ACTIVE to listOf("started"),
                    SilenceState.PENDING to listOf("later"),
                    SilenceState.EXPIRED to listOf("over", "old"),
                )
            assertEquals(expected, content.sections.map { it.state to it.silences.map { silence -> silence.id.value } })
            assertEquals(setOf(SilenceId("over")), content.assumedEnds)
            assertEquals(DataTime(readAt, isOutdated = true), content.time)
        }

    @Test
    fun `a current list has the states of the server`() =
        runTest {
            silences.silences += silence("clock of the phone is wrong", end = NOW - HOUR)
            val content = open().content()

            assertEquals(listOf(SilenceState.ACTIVE), content.sections.map { it.state })
            assertEquals(emptySet<SilenceId>(), content.assumedEnds)
        }

    @Test
    fun `each refused change can be sent again`() =
        runTest {
            silences.silences += first
            val viewModel = open()
            val refuse = { change: () -> Unit ->
                silences.error = StackError.NoNetwork(NetworkState.NONE)
                change()
                runCurrent()
                silences.error = null
                viewModel.retry()
                runCurrent()
            }

            refuse { viewModel.extend(first, SilencePeriod.ONE_HOUR) }
            assertEquals(listOf(NOW + HOUR.multipliedBy(2)), viewModel.shown().map { it.end })
            refuse { viewModel.undo() }
            assertEquals(listOf(first), viewModel.shown())
            refuse { viewModel.expire(first) }
            assertEquals(listOf(SilenceState.EXPIRED), viewModel.shown().map { it.state })
        }

    @Test
    fun `the list loads after the login`() =
        runTest {
            silences.silences += first
            silences.error = StackError.SignedOut
            screens.sessions.setState(PROFILE.id, SessionState.SignedOut)
            val viewModel = open()
            assertEquals(SilenceListState.Failed(StackError.SignedOut), viewModel.state.value)

            silences.error = null
            screens.sessions.setState(PROFILE.id, SIGNED_IN)
            runCurrent()

            assertEquals(listOf(first), viewModel.shown())
        }

    @Test
    fun `another profile never shows the silences of the last one`() =
        runTest {
            silences.silences += first
            val viewModel = open()

            val other = PROFILE.copy(id = ProfileId("work"))
            screens.profiles.save(other)
            screens.profiles.activate(other.id)
            viewModel.expire(first)
            runCurrent()

            assertEquals(SilenceListState.NoProfile, viewModel.state.value)
            assertEquals("the other profile keeps its silence", listOf(first), silences.silences)
        }

    @Test
    fun `without a profile the list says so`() =
        runTest {
            val viewModel = open(ScreenEnvironment(profiles = FakeProfileStore()))

            assertEquals(SilenceListState.NoProfile, viewModel.state.value)
        }

    @Test
    fun `a profile without an Alertmanager says so, and nothing is asked`() =
        runTest {
            screens.profiles.save(PROFILE.copy(alertmanagerUid = null))
            screens.silences.error = StackError.Unreachable
            val viewModel = open()
            assertEquals(SilenceListState.NoAlertmanager, viewModel.state.value)

            screens.silences.error = null
            screens.profiles.save(PROFILE)
            runCurrent()
            assertEquals(SilenceListState.Content(emptyList(), DataTime(NOW)), viewModel.state.value)
        }

    @Test
    fun `the next user sees no silence of the user before`() =
        runTest {
            silences.silences += first
            val viewModel = open()
            silences.error = StackError.Unreachable
            screens.sessions.setState(PROFILE.id, signedInAs("other"))
            runCurrent()

            assertEquals(SilenceListState.NoProfile, viewModel.state.value)
        }

    private fun TestScope.open(environment: ScreenEnvironment = screens): SilenceListViewModel {
        val viewModel = environment.list()
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    private fun SilenceListViewModel.content() = state.value as SilenceListState.Content

    private fun SilenceListViewModel.submission() = content().question?.submission

    private fun SilenceListViewModel.shown() = content().sections.flatMap { it.silences }
}
