package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.dr460nf1r3.dragoneye.core.backup.OpenedBackup
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.WORK
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SampleBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RestoreViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainThread = MainDispatcher(dispatcher)

    private val bench =
        BackupBench(TestScope(dispatcher), FakeProfileStore(HOME, WORK)).apply { files.files[PLACE] = byteArrayOf(1) }
    private val viewModel = bench.restore()
    private val summary = RestorePage.Summary(SampleBackup(), ownProfiles = 2)
    private val page get() = viewModel.state.value.page

    @Test
    fun `an encrypted file asks for its password until it is right`() {
        bench.backups.password = "secret"

        viewModel.read(PLACE)
        assertEquals(RestorePage.Password(), page)

        viewModel.decrypt("wrong")
        assertEquals(RestorePage.Password(isWrong = true), page)

        viewModel.decrypt("secret")
        assertEquals(summary, page)
        assertEquals(emptyList<Any>(), bench.backups.restored)
    }

    @Test
    fun `a double tap calculates one key and restores one time`() {
        bench.backups.password = "secret"
        viewModel.read(PLACE)
        val key = CompletableDeferred<Unit>()
        bench.backups.beforeAnswer = { key.await() }

        viewModel.decrypt("secret")
        viewModel.decrypt("secret")
        assertEquals(RestorePage.Password(isBusy = true), page)
        key.complete(Unit)
        assertEquals(listOf(null, "secret"), bench.backups.opened)

        val end = CompletableDeferred<Unit>()
        bench.backups.beforeAnswer = { end.await() }
        viewModel.restore()
        viewModel.restore()
        assertEquals(summary.copy(isBusy = true), page)
        end.complete(Unit)
        assertEquals(1, bench.backups.restored.size)
    }

    @Test
    fun `each file that is no backup has its reason`() {
        bench.backups.problem = OpenedBackup.Unreadable
        assertEquals(FileProblem.NO_BACKUP, problemOf(PLACE))

        bench.backups.problem = OpenedBackup.TooNew
        assertEquals(FileProblem.TOO_NEW, problemOf(PLACE))

        assertEquals(FileProblem.NOT_READ, problemOf("content://files/gone"))

        bench.files.isTooLarge = true
        assertEquals(FileProblem.NO_BACKUP, problemOf(PLACE))
    }

    @Test
    fun `a locked app restores nothing without an unlock`() {
        bench.lock.enabled.value = true
        bench.unlock.result = UnlockResult.Failed("Too many attempts")
        viewModel.read(PLACE)

        viewModel.restore()

        assertEquals(summary.copy(refusal = UnlockResult.Failed("Too many attempts")), page)
        assertEquals(emptyList<Any>(), bench.backups.restored)

        bench.unlock.result = UnlockResult.Unlocked
        viewModel.restore()
        assertEquals(1, bench.backups.restored.size)
    }

    @Test
    fun `a restore says how many profiles the app has now`() {
        viewModel.read(PLACE)
        viewModel.restore()

        assertEquals(RestorePage.Done(profiles = 3), page)
        assertTrue(viewModel.state.value.hasNewProfiles)
    }

    /** The onboarding must stay, because the app still needs a profile. */
    @Test
    fun `a backup without a profile brings none`() {
        bench.backups.backup = SampleBackup(profiles = emptyList())
        viewModel.read(PLACE)
        viewModel.restore()

        assertEquals(RestorePage.Done(profiles = 0), page)
        assertFalse(viewModel.state.value.hasNewProfiles)
    }

    @Test
    fun `a failed restore says so until the user has read it`() {
        bench.backups.error = StackError.StorageFailed
        viewModel.read(PLACE)
        viewModel.restore()
        assertEquals(RestorePage.Failed, page)

        viewModel.close()
        assertNull(page)
        val next = bench.restore()
        assertNull(next.state.value.page)
    }

    /** The app closes the settings with the first profile that is replaced, and a theme can be a part of the backup. */
    @Test
    fun `a restore goes on after the end of its screen`() {
        val store = ViewModelStore().apply { put("restore", viewModel) }
        val end = startRestoreUntilCompleted()

        store.clear()
        end.complete(Unit)

        assertEquals(RestoreRun.State.Done(profiles = 3), bench.run.state.value)
    }

    @Test
    fun `another screen shows a restore that still runs, and its failure`() {
        bench.backups.error = StackError.StorageFailed
        val end = startRestoreUntilCompleted()

        val next = bench.restore()
        assertEquals(RestorePage.Restoring, next.state.value.page)
        end.complete(Unit)

        assertEquals(RestorePage.Failed, next.state.value.page)
    }

    /** The card on the start screen has already told it. */
    @Test
    fun `a later screen does not repeat a success`() {
        viewModel.read(PLACE)
        viewModel.restore()

        assertEquals(RestoreState(), bench.restore().state.value)
    }

    @Test
    fun `closing the sheet stops a file that is still opening`() {
        val key = CompletableDeferred<Unit>()
        bench.backups.beforeAnswer = { key.await() }
        viewModel.read(PLACE)
        assertEquals(RestorePage.Reading, page)

        viewModel.close()
        key.complete(Unit)

        assertNull(page)
    }

    /** Nobody may think that the restore stopped with the sheet. */
    @Test
    fun `a failure opens the sheet again that the user closed`() {
        bench.backups.error = StackError.StorageFailed
        val end = startRestoreUntilCompleted()
        viewModel.close()
        assertNull(page)

        end.complete(Unit)

        assertEquals(RestorePage.Failed, page)
    }

    @Test
    fun `the welcome page also ends if the user closed the sheet`() {
        val end = startRestoreUntilCompleted()
        viewModel.close()
        end.complete(Unit)

        assertNull(page)
        assertTrue(viewModel.state.value.hasNewProfiles)
    }

    /** The end of the first restore would otherwise look like the one of the second file. */
    @Test
    fun `another file waits for the end of a restore`() {
        val end = startRestoreUntilCompleted()
        viewModel.close()

        viewModel.read(PLACE)
        assertEquals(RestorePage.Restoring, page)
        end.complete(Unit)

        assertEquals(RestorePage.Done(profiles = 3), page)
    }

    private fun startRestoreUntilCompleted(): CompletableDeferred<Unit> {
        val end = CompletableDeferred<Unit>()
        viewModel.read(PLACE)
        bench.backups.beforeAnswer = { end.await() }
        viewModel.restore()
        return end
    }

    private fun problemOf(address: String): FileProblem? {
        viewModel.read(address)
        return (page as? RestorePage.Unusable)?.problem
    }
}
