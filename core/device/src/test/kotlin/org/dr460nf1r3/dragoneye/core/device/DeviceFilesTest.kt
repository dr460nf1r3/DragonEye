package org.dr460nf1r3.dragoneye.core.device

import android.app.Application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.device.sealed.MemoryMasterKey
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.KeptContent
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.core.surface.choose
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.snapshot
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.security.ProviderException
import java.time.Instant

private val COUNTS = Reading(Dated(AlertCounts(mapOf(AlertSeverity.CRITICAL to 2)), Instant.EPOCH))

@RunWith(RobolectricTestRunner::class)
class DeviceFilesTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val forgotten = mutableListOf<Pair<ProfileId, ReadProblem?>>()
    private val forgottenAlerts = mutableListOf<ProfileId>()
    private val masterKey = MemoryMasterKey()
    private val files by lazy { open() }

    private fun open() =
        DeviceFiles(
            context = application,
            masterKey = masterKey,
            logger = FakeLogger(),
            userOf = { flowOf("dragon") },
            contents =
                setOf(
                    KeptContent { profile, problem -> forgotten += profile to problem },
                    KeptContent { profile, _ -> forgottenAlerts += profile },
                ),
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

    @Test
    fun `a deleted profile takes its snapshots, choices, queries and notifications with it`() =
        runTest {
            val profiles = listOf(ProfileId("home"), ProfileId("work"))
            profiles.forEach { id ->
                files.profiles.save(SAMPLE_PROFILE.copy(id = id))
                files.snapshots.write(id, snapshot(uid = "node", title = "Node"))
                files.choices.write(id, "node", VariableSelection())
                files.queryLogs.update(id) { it.withSaved("Up", ConsoleQuery("up")) }
                files.notifications.updateState(id) { it.copy(receivers = setOf("phone")) }
            }

            files.profiles.delete(profiles.first())

            assertEquals(
                profiles.drop(1),
                files.profiles.profiles
                    .first()
                    .map { it.id },
            )
            assertEquals(listOf(0, 1), profiles.map { files.snapshots.list(it).size })
            assertEquals(listOf(null, VariableSelection()), profiles.map { files.choices.read(it, "node") })
            assertEquals(
                listOf(0, 1),
                profiles.map { id ->
                    files.queryLogs
                        .log(id)
                        .first()
                        .saved
                        .size
                },
            )
            assertEquals(
                listOf(0, 1),
                profiles.map { id ->
                    files.notifications
                        .state(id)
                        .first()
                        .receivers
                        .size
                },
            )
        }

    @Test
    fun `the queries are only in an encrypted file, also those of an older version`() =
        runTest {
            val old = """{"logs":{"home":{"saved":[{"name":"Up","expression":"web-1","mode":"TABLE"}]}}}"""
            File(application.filesDir, "settings").mkdirs()
            File(application.filesDir, "settings/queries.json").writeText(old)

            val expressions =
                open()
                    .queryLogs
                    .log(SAMPLE_PROFILE.id)
                    .first()
                    .saved
                    .map { it.expression }

            assertEquals(listOf("web-1"), expressions)
            assertEquals(emptySet<String>(), filesIn(application.filesDir))
            assertEquals(setOf("keys", "sealed/queries"), filesIn(application.noBackupFilesDir))
            assertEquals(false, "web-1" in File(application.noBackupFilesDir, "sealed/queries").readText())
        }

    /** The queries of an older version need a key, and then the Keystore of the phone. */
    @Test
    fun `a busy keystore keeps the profile but not its other data, and the user can delete it again`() =
        runTest {
            val old = File(application.filesDir, "settings/queries.json")
            old.parentFile?.mkdirs()
            old.writeText("""{"logs":{"home":{"saved":[{"name":"Up","expression":"up","mode":"TABLE"}]}}}""")
            masterKey.fault = ProviderException("busy")
            files.profiles.save(SAMPLE_PROFILE)
            files.notifications.updateState(SAMPLE_PROFILE.id) { it.copy(receivers = setOf("phone")) }

            assertEquals(Outcome.Failure(StackError.StorageFailed), files.profiles.delete(SAMPLE_PROFILE.id))
            assertEquals("{}", stored("notifications.json"))
            assertEquals(SAMPLE_PROFILE, files.profiles.active.first())

            masterKey.fault = null
            assertEquals(Outcome.Success(Unit), files.profiles.delete(SAMPLE_PROFILE.id))
            assertEquals(listOf(null, false), listOf(files.profiles.active.first(), old.exists()))
        }

    /** The app waits only some seconds for the relay, so an answer can come after the end of the profile. */
    @Test
    fun `a late registration does not bring the state of a deleted profile back`() =
        runTest {
            files.profiles.save(SAMPLE_PROFILE)
            files.notifications.updateState(SAMPLE_PROFILE.id) { it.copy(receivers = setOf("phone")) }
            assertEquals(true, "phone" in stored("notifications.json"))

            files.profiles.delete(SAMPLE_PROFILE.id)
            files.notifications.updateState(SAMPLE_PROFILE.id) { it.copy(receivers = setOf("late")) }

            assertEquals("{}", stored("notifications.json"))
        }

    @Test
    fun `a deleted profile leaves no value for the widgets`() =
        runTest {
            files.profiles.save(SAMPLE_PROFILE)
            files.surfaces.update {
                it.choose(1, WidgetChoice.Alerts(SAMPLE_PROFILE.id)).copy(alerts = mapOf(SAMPLE_PROFILE.id to COUNTS))
            }
            assertEquals(true, "CRITICAL" in stored("surfaces.json"))

            files.profiles.delete(SAMPLE_PROFILE.id)

            assertEquals("""{"widgets":{"1":{"type":"alerts","profile":"home"}}}""", stored("surfaces.json"))
            assertEquals(
                emptyMap<Any, Any>(),
                files.surfaces.state
                    .first()
                    .alerts,
            )
        }

    @Test
    fun `another Grafana does not get the snapshots and choices of the old one`() =
        runTest {
            val oidc = LoginMethod.Oidc(issuer = "https://auth.lab", clientId = "app")
            val logins = listOf(LoginMethod.Password, LoginMethod.ServiceAccount, oidc)
            val profiles = logins.mapIndexed { index, login -> SAMPLE_PROFILE.copy(ProfileId("$index"), login = login) }
            profiles.forEach { profile ->
                files.profiles.save(profile)
                files.snapshots.write(profile.id, snapshot(uid = "node", title = "Node"))
                files.choices.write(profile.id, "node", VariableSelection())
            }

            profiles.forEach { files.profiles.save(it.copy(name = "Renamed")) }
            assertEquals(listOf(1, 1, 1), profiles.map { files.snapshots.list(it.id).size })

            profiles.drop(1).forEach { files.profiles.save(it.copy(grafanaUrl = "https://other.example.org")) }
            assertEquals(listOf(1, 0, 0), profiles.map { files.snapshots.list(it.id).size })
            assertEquals(listOf(VariableSelection(), null, null), profiles.map { files.choices.read(it.id, "node") })
            files.profiles.save(profiles.first().copy(grafanaUrl = "https://other.example.org"))
            assertEquals(emptyList<Any>(), files.snapshots.list(profiles.first().id))
        }

    @Test
    fun `another Grafana takes the history and the saved queries of the old one`() =
        runTest {
            files.profiles.save(SAMPLE_PROFILE)
            files.queryLogs.update(SAMPLE_PROFILE.id) { it.withSaved("Up", ConsoleQuery("up")) }

            files.profiles.save(SAMPLE_PROFILE.copy(name = "Renamed"))
            assertEquals(1, savedQueries())
            files.profiles.save(SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org"))

            assertEquals(0, savedQueries())
        }

    @Test
    fun `another Grafana leaves no value of the old one for the widgets`() =
        runTest {
            files.profiles.save(SAMPLE_PROFILE)
            files.surfaces.update { it.copy(alerts = mapOf(SAMPLE_PROFILE.id to COUNTS)) }

            files.profiles.save(SAMPLE_PROFILE.copy(name = "Renamed"))
            assertEquals(true, "CRITICAL" in stored("surfaces.json"))
            files.profiles.save(SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org"))

            assertEquals("{}", stored("surfaces.json"))
        }

    /** The watch keeps the names of the alerts, and nobody has to sign in to read them there. */
    @Test
    fun `another Grafana and a deletion remove the content outside of the files`() =
        runTest {
            files.profiles.save(SAMPLE_PROFILE)
            files.profiles.save(SAMPLE_PROFILE.copy(name = "Renamed"))
            assertEquals(emptyList<Any>(), forgotten)

            files.profiles.save(SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org"))
            assertEquals("before and after the change", List(2) { SAMPLE_PROFILE.id to null }, forgotten)

            files.profiles.delete(SAMPLE_PROFILE.id)
            assertEquals("before and after the delete", List(4) { SAMPLE_PROFILE.id to null }, forgotten)
        }

    @Test
    fun `another Grafana and a delete take the alerts of the profile away`() =
        runTest {
            files.profiles.save(SAMPLE_PROFILE)
            files.profiles.save(SAMPLE_PROFILE.copy(name = "Renamed"))
            assertEquals(emptyList<ProfileId>(), forgottenAlerts)

            files.profiles.save(SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org"))
            assertEquals("before and after the change", List(2) { SAMPLE_PROFILE.id }, forgottenAlerts)

            files.profiles.delete(SAMPLE_PROFILE.id)
            assertEquals("before and after the delete", List(4) { SAMPLE_PROFILE.id }, forgottenAlerts)
        }

    private suspend fun savedQueries(): Int {
        val log = files.queryLogs.log(SAMPLE_PROFILE.id).first()
        return log.saved.size
    }

    private fun stored(name: String) = File(application.filesDir, "settings/$name").readText()

    private fun filesIn(directory: File): Set<String> =
        directory
            .walk()
            .filter { it.isFile }
            .map { it.relativeTo(directory).path }
            .toSet()
}
