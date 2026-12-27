package org.dr460nf1r3.dragoneye.core.device

import android.app.Application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.device.sealed.MemoryMasterKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class DeviceFilesTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val files = DeviceFiles(application, MemoryMasterKey(), FakeLogger())

    @Test
    fun `keeps the encrypted files apart from the settings`() =
        runTest {
            files.sealedStorage.open("sessions", JsonDataSerializer(serializer<String>(), "")).updateData { "secret" }
            files.appLock.setEnabled(true)

            assertEquals(setOf("keys", "sealed/sessions"), filesIn(application.noBackupFilesDir))
            assertEquals(setOf("settings/app-lock.json"), filesIn(application.filesDir))
            assertEquals(null, files.profiles.active.first())
        }

    private fun filesIn(directory: File): Set<String> =
        directory
            .walk()
            .filter { it.isFile }
            .map { it.relativeTo(directory).path }
            .toSet()
}
