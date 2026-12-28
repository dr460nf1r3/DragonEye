package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileLogSettingsStoreTest {
    @get:Rule
    val folder = TemporaryFolder()
    private val changed = LogSettings(isWrapped = false, limit = 100)
    private var process = Job()
    private lateinit var store: FileLogSettingsStore

    @Before
    fun openStore() {
        val logger = FakeLogger()
        store = FileLogSettingsStore(SettingsFiles(folder.root, CoroutineScope(process), logger).logs(), logger)
    }

    @Test
    fun `lines wrap until the user changes it, also after a restart`() =
        runTest {
            assertEquals(LogSettings(isWrapped = true, limit = 500), store.settings.first())

            assertEquals(Outcome.Success(Unit), store.save(changed))
            process.cancelAndJoin()
            process = Job()
            openStore()

            assertEquals(changed, store.settings.first())
        }

    @Test
    fun `tells when the phone cannot keep a change`() =
        runTest {
            File(folder.root, "logs.json.tmp").mkdir()

            assertEquals(Outcome.Failure(StackError.StorageFailed), store.save(changed))
            assertEquals(LogSettings(), store.settings.first())
        }

    @Test
    fun `a damaged file gives the first settings`() =
        runTest {
            File(folder.root, "logs.json").writeText("{")

            assertEquals(LogSettings(), store.settings.first())
        }
}
