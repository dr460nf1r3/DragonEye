package org.dr460nf1r3.dragoneye.core.alerts.kept

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.kept.Dated
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.groupOf
import org.dr460nf1r3.dragoneye.testing.fakes.sampleSilence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

private val NOW = Instant.parse("2026-12-28T12:00:00Z")
private val PROFILE = SAMPLE_PROFILE.copy(alertmanagerUid = "alertmanager")
private val ALERTS = groupOf("InstanceDown").alerts
private val SILENCES = listOf(sampleSilence(SilenceState.ACTIVE))

@OptIn(ExperimentalCoroutinesApi::class)
class AlertKeeperTest {
    private val store = FakeKeptStore()

    @Test
    fun `keeps the last alerts and silences with their time`() =
        runTest {
            val keeper = keeper()
            keeper.onAlerts(PROFILE, Outcome.Success(ALERTS))
            keeper.onSilences(PROFILE, SILENCES)
            runCurrent()

            assertEquals(Dated(ALERTS, NOW), store.alerts(PROFILE))
            assertEquals(Dated(SILENCES, NOW), store.silences(PROFILE))
        }

    @Test
    fun `an empty list replaces the alerts, and a failure does not`() =
        runTest {
            val keeper = keeper()
            keeper.onAlerts(PROFILE, Outcome.Success(emptyList()))
            keeper.onAlerts(PROFILE, Outcome.Failure(StackError.Unreachable))
            runCurrent()

            assertEquals(Dated(emptyList<Any>(), NOW), store.alerts(PROFILE))
        }

    @Test
    fun `another Alertmanager of the same Grafana does not get the alerts`() =
        runTest {
            keeper().onAlerts(PROFILE, Outcome.Success(ALERTS))
            runCurrent()

            assertNull(store.alerts(PROFILE.copy(alertmanagerUid = "other")))
            assertNull(store.alerts(PROFILE.copy(alertmanagerUid = null)))
        }

    private fun TestScope.keeper() = AlertKeeper(KeptWriter(store, backgroundScope), Clock.fixed(NOW, ZoneOffset.UTC))
}
