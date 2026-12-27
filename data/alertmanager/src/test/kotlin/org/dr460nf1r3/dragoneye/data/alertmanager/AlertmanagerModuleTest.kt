package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceUnlock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

private val DISK = LabelMatcher(name = "alertname", value = "DiskFull")

class AlertmanagerModuleTest {
    private val source = FakeAlertSource()
    private val silences = FakeSilenceControl()
    private val appLock = FakeAppLockSettings()
    private val unlock = FakeDeviceUnlock(UnlockResult.Dismissed)
    private val draft =
        SilenceDraft(matchers = listOf(DISK), end = Instant.EPOCH, creator = "Dragon", comment = "New disks")

    @Test
    fun `the confirmation of the app follows the app lock`() =
        runTest {
            source.alerts += List(11, ::alert)
            val control =
                AlertmanagerModule.remoteControl(
                    source = source,
                    silences = silences,
                    appLock = appLock,
                    unlock = unlock,
                )

            appLock.enabled.value = true
            control.submit(SAMPLE_PROFILE, draft, isConfirmed = true)
            assertEquals("locked", 0, silences.saved.size)

            appLock.enabled.value = false
            control.submit(SAMPLE_PROFILE, draft, isConfirmed = true)
            assertEquals("not locked", 1, silences.saved.size)
        }

    private fun alert(number: Int) =
        Alert(
            fingerprint = Fingerprint("$number"),
            labels = mapOf("alertname" to "DiskFull"),
            annotations = emptyMap(),
            state = AlertState.ACTIVE,
            receivers = emptyList(),
            startedAt = Instant.EPOCH,
            silencedBy = emptyList(),
            generatorUrl = null,
        )
}
