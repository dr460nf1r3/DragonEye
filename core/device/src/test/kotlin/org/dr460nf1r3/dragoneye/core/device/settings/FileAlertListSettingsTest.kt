package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileAlertListSettingsTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `the choice stays after a restart`() =
        runTest {
            val process = Job()
            val settings = open(process)
            assertEquals(false, settings.hasAllProfiles.first())
            assertEquals(Outcome.Success(Unit), settings.setAllProfiles(true))
            process.cancelAndJoin()

            assertEquals(true, open(Job()).hasAllProfiles.first())
        }

    private fun open(process: Job): FileAlertListSettings {
        val logger = FakeLogger()
        return FileAlertListSettings(SettingsFiles(folder.root, CoroutineScope(process), logger).alertList(), logger)
    }
}
