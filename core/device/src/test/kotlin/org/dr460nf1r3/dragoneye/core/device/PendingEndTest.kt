package org.dr460nf1r3.dragoneye.core.device

import android.app.Application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.dashboard.model.RecentDashboard
import org.dr460nf1r3.dragoneye.core.device.sealed.MemoryMasterKey
import org.dr460nf1r3.dragoneye.core.kept.RefreshRun
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePendingEnds
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_AT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_TEXT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.keptText
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
import org.dr460nf1r3.dragoneye.testing.fakes.sampleChat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.time.Clock
import java.time.ZoneOffset

private val HOME = SAMPLE_PROFILE.id
private val SHOWN = mapOf(NotificationKey("group") to mapOf(Fingerprint("disk") to KEPT_AT))
private val TEMPLATE =
    SilenceTemplate(
        name = "Reboot",
        matchers = listOf(LabelMatcher(name = "instance", value = "web-1")),
        minutes = 30,
        comment = "",
    )
private val FULL = Outcome.Failure(StackError.StorageFailed)

/** The files while the data of a user who left is still in them, also for the same user after a new login. */
@RunWith(RobolectricTestRunner::class)
class PendingEndTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val files by lazy {
        DeviceFiles(
            context = application,
            masterKey = MemoryMasterKey(),
            logger = FakeLogger(),
            clock = Clock.fixed(KEPT_AT, ZoneOffset.UTC),
            life = ProfileLife(userOf = { flowOf("dragon") }, data = profileDataOf(FakePendingEnds()) { emptySet() }),
        )
    }

    @Before
    fun fill() {
        runBlocking {
            files.profiles.save(SAMPLE_PROFILE)
            files.kept.write(SAMPLE_PROFILE, keptText("alerts"))
            files.queryLogs.update(HOME) { it.withSaved("Up", ConsoleQuery("up")) }
            files.templates.update(HOME) { listOf(TEMPLATE) }
            files.recentDashboards.add(SAMPLE_PROFILE, RecentDashboard(uid = "node", openedAt = KEPT_AT))
            files.assistant.update(HOME) { it.copy(prompt = "Be short.") }
            files.chats.save(sampleChat(profile = HOME))
            files.investigations.updateState(HOME) { it.copy(starts = listOf(KEPT_AT)) }
            files.offline.updateState(HOME) {
                it.copy(hasStars = true, lastRun = RefreshRun(KEPT_AT, RefreshRun.End.COMPLETE, dashboards = 1))
            }
            files.notifications.updateState(HOME) { it.copy(shown = SHOWN) }
            files.surfaces.update {
                it.copy(alerts = mapOf(HOME to Reading(Dated(AlertCounts(emptyMap()), KEPT_AT))))
            }
        }
    }

    private suspend fun visible(): List<String> =
        listOfNotNull(
            "alerts".takeIf { files.kept.read(SAMPLE_PROFILE, KEPT_TEXT, "a") != null },
            "queries".takeIf {
                files.queryLogs
                    .log(HOME)
                    .first()
                    .saved
                    .isNotEmpty()
            },
            "templates".takeIf {
                files.templates
                    .templates(HOME)
                    .first()
                    .isNotEmpty()
            },
            "recent".takeIf {
                files.recentDashboards
                    .recent(SAMPLE_PROFILE)
                    .first()
                    .isNotEmpty()
            },
            "run".takeIf {
                files.offline
                    .state(HOME)
                    .first()
                    .run { hasStars || lastRun != null }
            },
            "shown".takeIf {
                files.notifications
                    .state(HOME)
                    .first()
                    .shown
                    .isNotEmpty()
            },
            "widget".takeIf {
                files.surfaces.state
                    .first()
                    .alerts[HOME]
                    ?.last != null
            },
            "chats".takeIf {
                files.chats
                    .chats(HOME)
                    .first()
                    .isNotEmpty()
            },
            "investigations".takeIf {
                files.investigations
                    .state(HOME)
                    .first()
                    .starts
                    .isNotEmpty()
            },
        )

    @Test
    fun `no file shows data that must go, until it is gone`() =
        runTest {
            val all =
                listOf(
                    "alerts",
                    "queries",
                    "templates",
                    "recent",
                    "run",
                    "shown",
                    "widget",
                    "chats",
                    "investigations",
                )
            assertEquals(all, visible())
            (ProfileEnd.entries - ProfileEnd.SESSION_ENDED).forEach { end ->
                files.pendingEnds.add(PendingEnd(HOME, end))
                assertEquals("$end", emptyList<String>(), visible())
                files.pendingEnds.remove(PendingEnd(HOME, end))
            }
        }

    @Test
    fun `the same user still reads the data that stays after a session`() =
        runTest {
            files.pendingEnds.add(PendingEnd(HOME, ProfileEnd.SESSION_ENDED))

            assertEquals(listOf("alerts", "queries", "templates", "recent"), visible())
        }

    @Test
    fun `without free storage the end counts until the process ends, and each file says that data is left`() =
        runTest {
            val plain = listOf("pending-ends", "profiles", "offline", "notifications").map { "settings/$it.json.tmp" }
            val blocked = plain.map { File(application.filesDir, it) }
            val names = listOf("queries", "silence-templates", "assistant")
            val sealed = names.map { File(application.noBackupFilesDir, "sealed/$it.tmp") }
            (blocked + sealed).forEach {
                assertTrue(File(it, "content").mkdirs())
            }

            files.pendingEnds.add(PendingEnd(HOME, ProfileEnd.DELETED))

            assertEquals(emptyList<String>(), visible())
            val stores = with(files) { listOf(savedProfiles, queryLogs, templates, offline, notifications, assistant) }
            assertEquals(List(6) { FULL }, stores.map { it.forget(HOME, ProfileEnd.DELETED) })
            assertEquals(FULL, files.offline.forget(HOME, ProfileEnd.SIGNED_OUT))
        }
}
