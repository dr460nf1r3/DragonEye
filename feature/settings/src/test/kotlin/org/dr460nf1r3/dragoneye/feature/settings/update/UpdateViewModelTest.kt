package org.dr460nf1r3.dragoneye.feature.settings.update

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.address.ReleasePage
import org.dr460nf1r3.dragoneye.core.update.ChangelogLine
import org.dr460nf1r3.dragoneye.core.update.CheckFailure
import org.dr460nf1r3.dragoneye.core.update.ReleaseAnswer
import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion
import org.dr460nf1r3.dragoneye.core.update.StartCard
import org.dr460nf1r3.dragoneye.core.update.UpdateState
import org.dr460nf1r3.dragoneye.core.update.choose
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class UpdateViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())
    private val bench = UpdateBench()

    @Test
    fun `the check is off and asks nobody until the user turns it on`() =
        runTest {
            val model = bench.viewModel()
            assertEquals(false, model.current().isOn)

            model.check()
            assertEquals(0, bench.source.requests)

            model.choose(isOn = true)
            assertEquals(true, model.current().isOn)
        }

    @Test
    fun `a check by hand shows the new version with the file of this flavor`() =
        runTest {
            bench.turnOn()
            val model = bench.viewModel()

            model.check()

            val expected =
                UpdateNotice(
                    version = "1.4.1",
                    file = "dragoneye-1.4.1-full.apk",
                    changes =
                        Changes(
                            version = "1.4.1",
                            lines = listOf(ChangelogLine.Item("New")),
                            page = ReleasePage(ReleaseVersion(major = 1, minor = 4, patch = 1)),
                            hasVersionsBetween = true,
                        ),
                )
            assertEquals(expected, model.current().notice)
            assertEquals(NOW, model.current().checkedAt)
        }

    @Test
    fun `a failed check shows its reason until the next one`() =
        runTest {
            bench.turnOn()
            val model = bench.viewModel()
            bench.source.answer = ReleaseAnswer.Failed(CheckFailure.LIMIT_REACHED)

            model.check()
            assertEquals(UpdateProgress(failure = CheckFailure.LIMIT_REACHED), model.current().progress)

            bench.source.answer = ReleaseAnswer.Found(NEWER)
            model.check()
            assertEquals(UpdateProgress(), model.current().progress)
        }

    @Test
    fun `two fast taps send one request`() =
        runTest {
            bench.turnOn()
            val answer = CompletableDeferred<Unit>()
            bench.source.beforeAnswer = answer::await
            val model = bench.viewModel()

            repeat(2) { model.check() }

            assertTrue(model.current().progress.isChecking)
            answer.complete(Unit)
            assertEquals(1, bench.source.requests)
            assertEquals(UpdateProgress(), model.current().progress)
        }

    @Test
    fun `a full phone says that the answer is not saved`() =
        runTest {
            bench.settings.error = StackError.StorageFailed
            val model = bench.viewModel()

            model.choose(isOn = true)

            assertEquals(false to true, model.current().let { it.isOn to it.progress.isSaveFailed })
        }

    @Test
    fun `the own changes need no network and no consent`() {
        val changes = bench.viewModel().ownChanges

        val expected =
            Changes(
                version = "1.2.0",
                lines = listOf(ChangelogLine.Heading("Features"), ChangelogLine.Item("Old")),
                page = null,
                hasVersionsBetween = false,
            )
        assertEquals(expected, changes)
        assertEquals(0, bench.source.requests)
    }

    @Test
    fun `the start screen asks a user with a profile one time`() =
        runTest {
            assertNull("the onboarding asks", bench.viewModel().current().card)
            val model = bench.viewModel(FakeProfileStore(HOME))
            assertEquals(StartCard.QUESTION, model.current().card)

            model.choose(isOn = false)

            assertNull(model.current().card)
        }

    @Test
    fun `the start screen shows an update until the user has seen it`() =
        runTest {
            bench.settings.state.value = UpdateState(known = INSTALLED.copy(minor = 1)).choose(isOn = false)
            val model = bench.viewModel(FakeProfileStore(HOME))
            assertEquals(StartCard.UPDATED, model.current().card)

            model.keepSeen()

            assertNull(model.current().card)
        }

    @Test
    fun `a user with the watch app sees which file the watch needs`() =
        runTest {
            bench.turnOn()
            val model = bench.viewModel()
            model.check()
            assertNull(model.current().notice?.watchFile)
            assertNull(model.current().ownWatchFile)

            bench.surfaces.update { it.copy(hasWatch = true) }

            assertEquals("dragoneye-1.4.1-wear.apk", model.current().notice?.watchFile)
            assertEquals("dragoneye-1.2.0-wear.apk", model.current().ownWatchFile)
        }

    private suspend fun UpdateViewModel.current() = state.filterNotNull().first()
}
