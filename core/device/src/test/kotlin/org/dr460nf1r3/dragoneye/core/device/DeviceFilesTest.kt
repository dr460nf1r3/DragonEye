package org.dr460nf1r3.dragoneye.core.device

import android.app.Application
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.device.sealed.MemoryMasterKey
import org.dr460nf1r3.dragoneye.core.kept.KeptHeader
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_AT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_TEXT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.keptText
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.time.Clock
import java.time.ZoneOffset

private const val OLD_QUERIES = """{"logs":{"home":{"saved":[{"name":"Up","expression":"web-1","mode":"TABLE"}]}}}"""
private const val OLD_PROFILE =
    """{"id":"home","name":"Home","login":{"type":"password"},"grafanaUrl":"https://grafana.example.org",""" +
        """"prometheusUid":"main","alertmanagerUid":"alerts","relayUrl":null,"areUserCertificatesTrusted":true}"""

@RunWith(RobolectricTestRunner::class)
class DeviceFilesTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val keptFiles = File(application.noBackupFilesDir, "kept")
    private var stores = emptySet<ProfileData>()
    private val masterKey = MemoryMasterKey()
    private val files by lazy { start() }

    private fun start(disk: CoroutineDispatcher = Dispatchers.IO) =
        DeviceFiles(
            context = application,
            masterKey = masterKey,
            logger = FakeLogger(),
            clock = Clock.fixed(KEPT_AT, ZoneOffset.UTC),
            life = ProfileLife(userOf = { flowOf("dragon") }, data = profileDataOf { stores }),
            disk = disk,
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

    /** The user is only known until the end of the session, so the start of the app gives the old queries to them. */
    @Test
    fun `the start of the app moves the queries of an older version to the encrypted file of their user`() {
        val settings = File(application.filesDir, "settings").apply { mkdirs() }
        File(settings, "profiles.json").writeText("""{"profiles":[$OLD_PROFILE],"active":"home"}""")
        File(settings, "queries.json").writeText(OLD_QUERIES)
        val disk = StandardTestDispatcher()

        start(disk)
        disk.scheduler.advanceUntilIdle()

        assertEquals(setOf("settings/profiles.json"), filesIn(application.filesDir))
        assertEquals(setOf("keys", "sealed/queries"), filesIn(application.noBackupFilesDir))
        assertFalse("web-1" in File(application.noBackupFilesDir, "sealed/queries").readText())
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
                files.choices.write(SAMPLE_PROFILE, "node", VariableSelection())
            }

            suspend fun hasChoices(profile: Profile) = files.choices.read(profile, "node") != null
            stores = setOf(files.kept, files.queryLogs, files.notifications, files.choices)
            fill()
            val hasFirst = hasChoices(SAMPLE_PROFILE)
            files.profiles.save(SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org"))
            assertEquals(listOf(0, 0, 1), sizes(home))
            files.profiles.save(SAMPLE_PROFILE)
            assertEquals(true to false, hasFirst to hasChoices(SAMPLE_PROFILE))

            fill()
            files.profiles.delete(home)
            files.profiles.save(SAMPLE_PROFILE)
            assertEquals(listOf(0, 0, 0) to false, sizes(home) to hasChoices(SAMPLE_PROFILE))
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

    @Test
    fun `nothing reads what is left of the data while the switch is off`() =
        runTest {
            files.profiles.save(SAMPLE_PROFILE)
            files.kept.write(SAMPLE_PROFILE, keptText("left"))
            files.offline.setEnabled(false)

            assertEquals(null, files.kept.read(SAMPLE_PROFILE, KEPT_TEXT, "a"))
            assertEquals(emptyList<KeptHeader>(), files.kept.headers(SAMPLE_PROFILE, KEPT_TEXT))
        }

    /** The process can end between the choice of the user and the deletion. */
    @Test
    fun `the start of the app deletes what is left of the data while the switch is off`() =
        assertEquals(emptySet<String>(), leftAfterStart(isOn = false))

    @Test
    fun `the start of the app keeps the data while the switch is on`() =
        assertEquals(setOf("profile/entry"), leftAfterStart(isOn = true))

    private fun leftAfterStart(isOn: Boolean): Set<String> {
        File(keptFiles, "profile").mkdirs()
        File(keptFiles, "profile/entry").writeText("left")
        File(application.filesDir, "settings").mkdirs()
        File(application.filesDir, "settings/offline.json").writeText("""{"isOn":$isOn}""")
        val disk = StandardTestDispatcher()
        start(disk)
        disk.scheduler.advanceUntilIdle()
        return filesIn(keptFiles)
    }

    /** The files are of an earlier process, whose master key Android lost. */
    @Test
    fun `a new key deletes the encrypted data in the running process and nothing else`() =
        runTest {
            val old = listOf("keys", "sealed/choices", "kept/profile/entry")
            old.map { File(application.noBackupFilesDir, it) }.forEach { file ->
                file.parentFile?.mkdirs()
                file.writeBytes(byteArrayOf(0, 0, 0, 1) + "encrypted".encodeToByteArray())
            }

            suspend fun save() {
                files.kept.write(SAMPLE_PROFILE, keptText("alerts"))
                files.choices.write(SAMPLE_PROFILE, "node", VariableSelection())
            }

            suspend fun isSaved() =
                listOf(files.choices.read(SAMPLE_PROFILE, "node"), files.kept.read(SAMPLE_PROFILE, KEPT_TEXT, "a"))
                    .map { it != null }
            files.profiles.save(SAMPLE_PROFILE)
            files.appLock.setEnabled(true)
            save()
            assertEquals("the key counts as lost", true, files.storageKey.missing.first())
            assertEquals(setOf("profile/entry"), filesIn(keptFiles))

            assertEquals(Outcome.Success(Unit), files.storageKey.replaceMissing())

            assertEquals(listOf(false, false), isSaved())
            assertEquals(emptySet<String>(), filesIn(keptFiles))
            save()
            assertEquals(listOf(true, true), isSaved())
            assertEquals(listOf(SAMPLE_PROFILE), files.profiles.profiles.first())
            assertEquals(true, files.appLock.enabled.first())
        }

    private suspend fun sizes(profile: ProfileId): List<Int> =
        listOf(
            filesIn(keptFiles),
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
