package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.core.notify.QuietHours
import org.dr460nf1r3.dragoneye.core.notify.RefreshScope
import org.dr460nf1r3.dragoneye.core.notify.SeverityRule
import org.dr460nf1r3.dragoneye.core.notify.SilenceRule
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.contract.NotificationStoreContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant
import java.time.LocalTime

class FileNotificationStoreTest : NotificationStoreContract() {
    @get:Rule
    val folder = TemporaryFolder()
    private var process = Job()
    private lateinit var file: FileNotificationStore
    override val store: NotificationStore get() = file
    private val home = SAMPLE_PROFILE.id
    private val work = ProfileId("work")
    private val registered =
        ProfileNotifications(
            receivers = setOf("phone"),
            device = DeviceId("8d8ac610-566d-4ef0-9c22-186b2a5ed793"),
            way = PushWay.UNIFIED_PUSH,
            registeredAt = Instant.EPOCH,
            shown = mapOf(NotificationKey("group") to mapOf(Fingerprint("a") to Instant.EPOCH)),
            waiting = RefreshScope.Alerts(setOf(Fingerprint("b"))),
            silences = mapOf(SilenceId("one") to Instant.EPOCH),
        )

    @Before
    fun openStore() {
        val logger = FakeLogger()
        file =
            FileNotificationStore(
                file = SettingsFiles(folder.root, CoroutineScope(process), logger).notifications(),
                profiles = profiles,
                pending = flowOf(emptySet()),
                logger = logger,
            )
    }

    /**
     * A directory in the place of the file that is written first has the same effect as a full disk. The store
     * removes an empty one after the first failure.
     */
    override fun setFull(isFull: Boolean) {
        val blocked = File(folder.root, "notifications.json.tmp")
        assertTrue(if (isFull) File(blocked, "content").mkdirs() else blocked.deleteRecursively())
    }

    @Test
    fun `keeps the rules and the state of each profile after a restart`() =
        runTest {
            val rules =
                NotificationRules(
                    severities = mapOf(AlertSeverity.INFO to SeverityRule(Delivery.NONE, Delivery.NONE)),
                    quietHours = QuietHours(start = LocalTime.of(22, 0), end = LocalTime.of(7, 30)),
                    silences = SilenceRule(isOn = false, leadMinutes = 60, isForAll = true),
                )
            store.updateRules { rules }
            store.updateState(home) { registered }

            process.cancelAndJoin()
            process = Job()
            openStore()

            assertEquals(rules, store.rules.first())
            assertEquals(registered, store.state(home).first())
            assertEquals(ProfileNotifications(), store.state(work).first())
        }

    @Test
    fun `only a deleted profile takes the choices of the user with it`() =
        runTest {
            store.updateState(home) { registered }
            (ProfileEnd.entries - ProfileEnd.DELETED).forEach { file.forget(home, it) }
            assertEquals(registered, store.state(home).first())
            store.updateState(work) { registered }

            file.forget(home, ProfileEnd.DELETED)

            assertEquals(ProfileNotifications(), store.state(home).first())
            assertEquals(registered, store.state(work).first())
        }
}
