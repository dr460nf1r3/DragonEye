package org.dr460nf1r3.dragoneye.core.device

import android.app.Application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.device.sealed.MemoryMasterKey
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_AT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_TEXT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.keptText
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.time.Clock
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class DeviceFilesTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private var stores = emptySet<ProfileData>()
    private val files =
        DeviceFiles(
            context = application,
            masterKey = MemoryMasterKey(),
            logger = FakeLogger(),
            clock = Clock.fixed(KEPT_AT, ZoneOffset.UTC),
            life = ProfileLife(userOf = { flowOf("dragon") }, data = AllProfileData { stores }),
        )

    @Test
    fun `keeps the encrypted files apart from the settings`() =
        runTest {
            files.sealedStorage.open("sessions", JsonDataSerializer(serializer<String>(), "")).updateData { "secret" }
            files.appLock.setEnabled(true)

            assertEquals(setOf("keys", "sealed/sessions"), filesIn(application.noBackupFilesDir))
            assertEquals(setOf("settings/app-lock.json"), filesIn(application.filesDir))
            assertEquals(null, files.profiles.active.first())
        }

    /** The stores of the other modules are in the set of the app too. */
    @Test
    fun `the end of a profile reaches the stores of the files`() =
        runTest {
            val home = SAMPLE_PROFILE.id

            suspend fun fill() {
                files.profiles.save(SAMPLE_PROFILE)
                files.kept.write(SAMPLE_PROFILE, keptText("alerts"))
                files.queryLogs.update(home) { it.withSaved("Up", ConsoleQuery("up")) }
                files.notifications.updateState(home) { it.copy(receivers = setOf("phone")) }
            }
            stores = setOf(files.kept, files.queryLogs, files.notifications)
            fill()
            files.profiles.save(SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org"))
            assertEquals(listOf(0, 0, 1), sizes(home))

            fill()
            files.profiles.delete(home)
            files.profiles.save(SAMPLE_PROFILE)
            assertEquals(listOf(0, 0, 0), sizes(home))
        }

    /** With OIDC the login stays, so nothing else refuses the answer that is still on its way. */
    @Test
    fun `an answer of the Grafana before is not kept after a change of the address`() =
        runTest {
            val moved = SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org")
            files.profiles.save(SAMPLE_PROFILE)
            files.profiles.save(moved)

            files.kept.write(SAMPLE_PROFILE, keptText("late"))
            assertEquals(null, files.kept.read(moved, KEPT_TEXT, "a"))

            files.kept.write(moved, keptText("current"))
            files.kept.write(SAMPLE_PROFILE, keptText("later"))
            assertEquals("current", files.kept.read(moved, KEPT_TEXT, "a")?.value)
        }

    @Test
    fun `the switch of the offline data stops the writer`() =
        runTest {
            files.profiles.save(SAMPLE_PROFILE)
            files.offline.setEnabled(false)
            files.keptWriter.save(SAMPLE_PROFILE, keptText("unwanted"))
            files.keptWriter.flush()
            assertEquals(null, files.kept.read(SAMPLE_PROFILE, KEPT_TEXT, "a"))

            files.offline.setEnabled(true)
            files.keptWriter.save(SAMPLE_PROFILE, keptText("wanted"))
            files.keptWriter.flush()
            assertEquals("wanted", files.kept.read(SAMPLE_PROFILE, KEPT_TEXT, "a")?.value)
        }

    private suspend fun sizes(profile: ProfileId): List<Int> =
        listOf(
            filesIn(File(application.noBackupFilesDir, "kept")),
            files.queryLogs
                .log(profile)
                .first()
                .saved,
            files.notifications
                .state(profile)
                .first()
                .receivers,
        ).map { it.size }

    private fun filesIn(directory: File): Set<String> =
        directory
            .walk()
            .filter { it.isFile }
            .map { it.relativeTo(directory).path }
            .toSet()
}
