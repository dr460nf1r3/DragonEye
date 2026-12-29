package org.dr460nf1r3.dragoneye.core.alerts.kept

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.Dated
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
            keeper.onSilences(PROFILE, Outcome.Success(SILENCES))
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
            keeper.onAlerts(PROFILE, Outcome.Failure(StackError.SignedOut))
            runCurrent()

            assertEquals(Dated(emptyList<Any>(), NOW), store.alerts(PROFILE))
        }

    /** The user has no right to them now, or the Alertmanager is gone. */
    @Test
    fun `a refusal deletes the entry at once`() =
        runTest {
            val keeper = keeper()
            listOf(StackError.Forbidden(null), StackError.NotFound).forEach { error ->
                store.write(PROFILE, KeptEntry(KEPT_ALERTS, "alertmanager", Dated(ALERTS, NOW)))
                store.write(PROFILE, KeptEntry(KEPT_SILENCES, "alertmanager", Dated(SILENCES, NOW)))

                keeper.onAlerts(PROFILE, Outcome.Failure(error))
                assertEquals(null to SILENCES, store.alerts(PROFILE)?.value to store.silences(PROFILE)?.value)
                keeper.onSilences(PROFILE, Outcome.Failure(error))
                assertNull(store.silences(PROFILE))
            }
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
