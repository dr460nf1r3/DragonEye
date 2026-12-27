package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.core.notify.QuietHours
import org.dr460nf1r3.dragoneye.core.notify.SeverityRule
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Instant
import java.time.LocalTime

class FileNotificationStoreTest {
    @get:Rule
    val folder = TemporaryFolder()
    private var process = Job()
    private lateinit var store: FileNotificationStore
    private val home = SAMPLE_PROFILE.id
    private val work = ProfileId("work")
    private val registered =
        ProfileNotifications(
            receivers = setOf("phone"),
            device = DeviceId("8d8ac610-566d-4ef0-9c22-186b2a5ed793"),
            way = PushWay.UNIFIED_PUSH,
            registeredAt = Instant.EPOCH,
            shown = mapOf(NotificationKey("group") to mapOf(Fingerprint("a") to Instant.EPOCH)),
        )

    @Before
    fun openStore() {
        val files = SettingsFiles(folder.root, CoroutineScope(process), FakeLogger())
        store = FileNotificationStore(files.notifications())
    }

    @Test
    fun `keeps the rules and the state of each profile after a restart`() =
        runTest {
            val rules =
                NotificationRules(
                    severities = mapOf(AlertSeverity.INFO to SeverityRule(Delivery.NONE, Delivery.NONE)),
                    quietHours = QuietHours(start = LocalTime.of(22, 0), end = LocalTime.of(7, 30)),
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
    fun `a deleted profile takes its state with it`() =
        runTest {
            store.updateState(home) { registered }
            store.updateState(work) { registered }

            CascadingProfileStore(FakeProfileStore(SAMPLE_PROFILE), store::delete).delete(home)

            assertEquals(ProfileNotifications(), store.state(home).first())
            assertEquals(registered, store.state(work).first())
        }
}
