package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.update.Release
import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion
import org.dr460nf1r3.dragoneye.core.update.UpdateChoice
import org.dr460nf1r3.dragoneye.core.update.UpdateSettings
import org.dr460nf1r3.dragoneye.core.update.UpdateState
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.contract.UpdateSettingsContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant

class FileUpdateSettingsTest : UpdateSettingsContract() {
    @get:Rule
    val folder = TemporaryFolder()
    private val process = Job()
    override val settings: UpdateSettings by lazy { settingsOf(process) }

    /** The files of the other settings have the same blockade, see [FileNotificationStoreTest]. */
    override fun setFull(isFull: Boolean) {
        val blocked = File(folder.root, "updates.json.tmp")
        assertTrue(if (isFull) File(blocked, "content").mkdirs() else blocked.deleteRecursively())
    }

    @Test
    fun `keeps the answer and the result after a restart`() =
        runTest {
            val version = ReleaseVersion(major = 1, minor = 3, patch = 0)
            val state =
                UpdateState(
                    choice = UpdateChoice.ON,
                    latest = Release(version, changes = "- A"),
                    checkedAt = Instant.EPOCH,
                    announced = version,
                    known = version.copy(minor = 2),
                )
            settings.update { state }

            process.cancelAndJoin()

            assertEquals(state, settingsOf(Job()).state.first())
        }

    private fun settingsOf(process: Job): UpdateSettings {
        val logger = FakeLogger()
        return FileUpdateSettings(SettingsFiles(folder.root, CoroutineScope(process), logger).updates(), logger)
    }
}
