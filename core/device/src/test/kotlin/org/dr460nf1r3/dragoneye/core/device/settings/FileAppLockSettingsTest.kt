package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileAppLockSettingsTest {
    @get:Rule
    val folder = TemporaryFolder()
    private var process = Job()
    private lateinit var files: SettingsFiles

    @Before
    fun openFiles() {
        files = SettingsFiles(folder.root, CoroutineScope(process), FakeLogger())
    }

    @Test
    fun `the app lock is off until the user turns it on`() =
        runTest {
            val settings = FileAppLockSettings(files.appLock(), FakeLogger())
            assertEquals(false, settings.enabled.first())

            settings.setEnabled(true)
            restart()

            assertEquals(true, FileAppLockSettings(files.appLock(), FakeLogger()).enabled.first())
        }

    @Test
    fun `a damaged setting does not turn the app lock off`() =
        runTest {
            File(folder.root, "app-lock.json").writeText("")

            assertEquals(true, FileAppLockSettings(files.appLock(), FakeLogger()).enabled.first())
        }

    private suspend fun restart() {
        process.cancelAndJoin()
        process = Job()
        openFiles()
    }
}
