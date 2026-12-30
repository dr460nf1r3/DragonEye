package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.WORK
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.ZoneId

class CreateBackupViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val bench = BackupBench(TestScope(), FakeProfileStore(HOME, WORK))
    private val viewModel = bench.create()
    private val page get() = viewModel.page.value

    @Test
    fun `the backup is complete before the user chooses a place`() {
        viewModel.open()
        assertEquals(CreatePage.Form(profiles = 2), page)

        viewModel.create("secret")

        assertEquals(CreatePage.Ready(isEncrypted = true, isPickerDue = true), page)
        assertEquals(listOf<String?>("secret"), bench.backups.created)
        assertEquals(emptyMap<String, ByteArray>(), bench.files.files)

        viewModel.keepPickerOpen()
        saveAt(PLACE)

        assertArrayEquals(bench.backups.file, bench.files.files[PLACE])
        assertEquals(CreatePage.Done(isEncrypted = true), page)
    }

    @Test
    fun `the name of the file has the day of the phone`() {
        assertEquals("dragoneye-2026-12-30.dragoneye", viewModel.fileName())
        bench.zone.zone = ZoneId.of("Europe/Berlin")
        assertEquals("dragoneye-2026-12-31.dragoneye", viewModel.fileName())
    }

    @Test
    fun `a double tap makes one backup`() {
        val answer = CompletableDeferred<Unit>()
        bench.backups.beforeAnswer = { answer.await() }
        viewModel.open()

        viewModel.create("secret")
        viewModel.create("secret")
        assertEquals(CreatePage.Form(profiles = 2, isBusy = true), page)
        answer.complete(Unit)

        assertEquals(1, bench.backups.created.size)
    }

    @Test
    fun `a locked app creates nothing without an unlock`() {
        bench.lock.enabled.value = true
        bench.unlock.result = UnlockResult.Dismissed
        viewModel.open()

        viewModel.create("secret")

        assertEquals(CreatePage.Form(profiles = 2, problem = CreateProblem.Locked(UnlockResult.Dismissed)), page)
        assertEquals(emptyList<String?>(), bench.backups.created)

        bench.unlock.result = UnlockResult.Unlocked
        viewModel.create("secret")
        assertEquals(1, bench.backups.created.size)
    }

    @Test
    fun `an app without a lock asks for no unlock`() {
        viewModel.open()
        viewModel.create(null)

        assertEquals(0, bench.unlock.requests)
        assertEquals(CreatePage.Ready(isEncrypted = false, isPickerDue = true), page)
    }

    @Test
    fun `data that the phone cannot read makes no backup`() {
        bench.backups.error = StackError.StorageFailed
        viewModel.open()

        viewModel.create("secret")

        assertEquals(CreatePage.Form(profiles = 2, problem = CreateProblem.NotCreated), page)
    }

    @Test
    fun `a file that is not complete goes away, and the backup can go to another place`() {
        bench.files.isFull = true
        viewModel.open()
        viewModel.create("secret")

        saveAt(PLACE)

        assertEquals(emptyMap<String, ByteArray>(), bench.files.files)
        assertEquals(CreatePage.Ready(isEncrypted = true, problem = SaveProblem.NOT_WRITTEN), page)

        bench.files.isFull = false
        saveAt("content://files/other")
        assertArrayEquals(bench.backups.file, bench.files.files["content://files/other"])
        assertEquals(1, bench.backups.created.size)
    }

    @Test
    fun `the user hears of an incomplete file that the app cannot delete`() {
        bench.files.isFull = true
        bench.files.isDeletable = false
        viewModel.open()
        viewModel.create("secret")

        saveAt(PLACE)

        assertEquals(CreatePage.Ready(isEncrypted = true, problem = SaveProblem.FILE_LEFT), page)
    }

    @Test
    fun `the write goes on after the end of the screen`() {
        val space = CompletableDeferred<Unit>()
        bench.files.beforeWrite = { space.await() }
        val store = ViewModelStore().apply { put("create", viewModel) }
        viewModel.open()
        viewModel.create("secret")

        saveAt(PLACE)
        store.clear()
        space.complete(Unit)

        assertArrayEquals(bench.backups.file, bench.files.files[PLACE])
    }

    /** Closing the sheet must not hide that the backup is not on the phone. */
    @Test
    fun `a write that ends after the user closed the sheet shows its end`() {
        val space = CompletableDeferred<Unit>()
        bench.files.beforeWrite = { space.await() }
        bench.files.isFull = true
        viewModel.open()
        viewModel.create("secret")
        saveAt(PLACE)

        viewModel.close()
        assertNull(page)
        space.complete(Unit)

        assertEquals(CreatePage.Ready(isEncrypted = true, problem = SaveProblem.NOT_WRITTEN), page)
    }

    @Test
    fun `a closed sheet forgets the backup`() {
        viewModel.open()
        viewModel.create("secret")
        viewModel.close()
        assertNull(page)

        saveAt(PLACE)

        assertEquals(CreatePage.Lost(isFileLeft = false), page)
    }

    /** The picker makes the file, and Android gives its address to the next process. */
    @Test
    fun `the end of the process while the picker is open leaves no empty file`() {
        saveAt(PLACE)

        assertEquals(emptyMap<String, ByteArray>(), bench.files.files)
        assertEquals(CreatePage.Lost(isFileLeft = false), page)
    }

    @Test
    fun `the user hears of an empty file that the app cannot delete`() {
        bench.files.isDeletable = false
        saveAt(PLACE)

        assertEquals(CreatePage.Lost(isFileLeft = true), page)
    }

    /** The user can choose an older backup, which the new process did not touch yet. */
    @Test
    fun `the end of the process deletes no file with a content`() {
        val older = byteArrayOf(9)
        bench.files.files[PLACE] = older

        viewModel.save(PLACE)

        assertArrayEquals(older, bench.files.files[PLACE])
        assertEquals(CreatePage.Lost(isFileLeft = false), page)
    }

    @Test
    fun `a phone without a picker says so`() {
        viewModel.open()
        viewModel.create("secret")
        viewModel.reportNoPicker()

        assertEquals(CreatePage.Ready(isEncrypted = true, problem = SaveProblem.NO_PICKER), page)
    }

    private fun saveAt(address: String) {
        bench.files.files.putIfAbsent(address, byteArrayOf())
        viewModel.save(address)
    }
}
