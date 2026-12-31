package org.dr460nf1r3.dragoneye.core.device.share

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.device.DeviceFiles
import org.dr460nf1r3.dragoneye.core.device.ProfileLife
import org.dr460nf1r3.dragoneye.core.device.sealed.MemoryMasterKey
import org.dr460nf1r3.dragoneye.core.model.SharedFile
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.MovedClock
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

/** What another app can do with the address of a shared file. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ShareAccessTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val authority = "${application.packageName}.shared"
    private val dispatcher = UnconfinedTestDispatcher()
    private val files =
        DeviceFiles(
            context = application,
            masterKey = MemoryMasterKey(),
            logger = FakeLogger(),
            clock = MovedClock(),
            life = ProfileLife(userOf = { flowOf("dragon") }, data = profileDataOf { emptySet() }),
            disk = dispatcher,
        )

    @Test
    fun `the address gives the file and tells neither the profile nor the user`() =
        runTest(dispatcher) {
            files.profiles.save(SAMPLE_PROFILE)
            val file = SharedFile("CPU.csv") { it.write("a,b".toByteArray()) }
            val address = Uri.parse(files.shares.save(SAMPLE_PROFILE, file).expectSuccess())

            val text = application.contentResolver.openInputStream(address)?.use { it.readBytes().decodeToString() }

            assertEquals("a,b", text)
            assertEquals("CPU.csv", address.lastPathSegment)
            assertEquals(false, listOf(SAMPLE_PROFILE.id.value, "dragon").any { it in checkNotNull(address.path) })
        }

    @Test
    fun `an app needs a grant for each file`() {
        val provider = ComponentName(application, FileProvider::class.java)
        val info = application.packageManager.getProviderInfo(provider, 0)

        assertEquals(false to true, info.exported to info.grantUriPermissions)
    }

    @Test
    fun `no other file of the app has an address`() {
        val others =
            listOf(application.filesDir, application.noBackupFilesDir, application.cacheDir).map { File(it, "x") }

        others.forEach { file ->
            file.writeText("secret")
            assertThrows(IllegalArgumentException::class.java) {
                FileProvider.getUriForFile(application, authority, file)
            }
        }
        assertThrows(SecurityException::class.java) {
            val other = Uri.parse("content://$authority/shared/..%2F..%2Ffiles%2Fx")
            application.contentResolver.openInputStream(other)?.use { it.read() }
        }
    }
}
