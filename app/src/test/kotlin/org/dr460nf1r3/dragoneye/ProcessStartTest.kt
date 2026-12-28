package org.dr460nf1r3.dragoneye

import android.Manifest
import android.service.quicksettings.TileService
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.startup.InitializationProvider
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.Worker
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import org.dr460nf1r3.dragoneye.push.work.NotificationWork
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.util.concurrent.TimeUnit

/** The start of the process with the real manifest. Robolectric does not create the providers by itself. */
@RunWith(RobolectricTestRunner::class)
class ProcessStartTest {
    @get:Rule(order = 0)
    val keystore = FakeKeystore()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val application get() = compose.activity.application as DragonEyeApplication

    // Android creates the service from the manifest, and its class is internal in its module.
    private val tile by lazy {
        val name = "org.dr460nf1r3.dragoneye.surface.tile.AlertTileService"
        Robolectric.setupService(Class.forName(name).asSubclass(TileService::class.java))
    }

    // The app only needs the store of the surfaces here, so its entry point stays internal in its module.
    private val surfaces by lazy {
        val graph = Class.forName("org.dr460nf1r3.dragoneye.surface.SurfaceEntryPoint")
        graph.getMethod("surfaceStore").invoke(EntryPointAccessors.fromApplication(application, graph)) as SurfaceStore
    }
    private val graph get() = EntryPointAccessors.fromApplication<NotificationWork>(application)
    private val work get() = WorkManager.getInstance(application)

    // Two initialisations of WorkManager throw an exception, so the providers start after its first use.
    @Test
    fun `the push, the surfaces and the update check share one work manager`() {
        waitForWork("registration")
        Robolectric.setupContentProvider(InitializationProvider::class.java)
        val app = RealScreens(compose).apply { addProfile() }

        tile.onTileAdded()
        runBlocking { graph.queue().refreshSilences(app.profile()) }

        waitForWork("surface-refresh")
        waitForWork("silences-${app.profile().value}")
        assertEquals("nobody has agreed to the check", emptyList<WorkInfo>(), workOf("update-check"))
        app.openUpdates().performClick()
        waitForWork("update-check")
    }

    @Test
    fun `the offline data stops the work that nobody wants`() {
        val leftOver = PeriodicWorkRequestBuilder<Worker>(1, TimeUnit.DAYS).addTag("offline").build()
        work.enqueue(leftOver)

        RealScreens(compose).addProfile()

        compose.waitFor("the work still exists") {
            runBlocking { work.getWorkInfoByIdFlow(leftOver.id).first() }?.state == WorkInfo.State.CANCELLED
        }
    }

    @Test
    fun `the refresh of a push gives its answer to the surfaces`() {
        RealScreens(compose).addProfile()
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val answer =
            runBlocking {
                val profile = checkNotNull(graph.profiles().active.first())
                surfaces.update { it.copy(hasTile = true) }
                graph.notifier().refresh(profile)
                surfaces.state.first().alerts[profile.id]
            }

        assertEquals("a profile without a login", ReadProblem.SIGNED_OUT, answer?.problem)
    }

    /**
     * The file has a query from an older version, which did not store its user. The encryption adds some bytes, so only
     * an encrypted file without the query is shorter than the query.
     */
    @Test
    fun `the process deletes the history of a profile without a session`() {
        val plain = File(application.filesDir, "settings/queries.json")
        val encrypted = File(application.noBackupFilesDir, "sealed/queries")
        val entry = """{"expression":"${"up + ".repeat(100)}up","mode":"TABLE","ranAt":"2026-12-27T14:30:00Z"}"""
        plain.parentFile?.mkdirs()
        plain.writeText("""{"logs":{"${SAMPLE_PROFILE.id.value}":{"past":[$entry]}}}""")

        runBlocking { graph.profiles().save(SAMPLE_PROFILE) }

        compose.waitFor("the history stays") { !plain.exists() && encrypted.length() in 1..<entry.length }
    }

    private fun waitForWork(name: String) =
        compose.waitFor("$name is not scheduled") {
            workOf(name).any { it.state == WorkInfo.State.ENQUEUED }
        }

    private fun workOf(name: String) = runBlocking { work.getWorkInfosForUniqueWorkFlow(name).first() }
}
