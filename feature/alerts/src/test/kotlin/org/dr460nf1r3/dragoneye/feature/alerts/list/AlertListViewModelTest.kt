package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertFilter
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.NAME_LABEL
import org.dr460nf1r3.dragoneye.core.alerts.kept.KEPT_ALERTS
import org.dr460nf1r3.dragoneye.core.alerts.kept.KEPT_SILENCES
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.alerts.AlertBench
import org.dr460nf1r3.dragoneye.feature.alerts.NOW
import org.dr460nf1r3.dragoneye.feature.alerts.PROFILE
import org.dr460nf1r3.dragoneye.feature.alerts.SIGNED_IN
import org.dr460nf1r3.dragoneye.feature.alerts.alert
import org.dr460nf1r3.dragoneye.feature.alerts.groups
import org.dr460nf1r3.dragoneye.feature.alerts.matcher
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.ShownAlerts
import org.dr460nf1r3.dragoneye.feature.alerts.settle
import org.dr460nf1r3.dragoneye.feature.alerts.show
import org.dr460nf1r3.dragoneye.feature.alerts.silence
import org.dr460nf1r3.dragoneye.feature.alerts.silencedBy
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.signedInAs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import kotlin.time.Duration.Companion.seconds

class AlertListViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val bench =
        AlertBench(
            alert(name = "DiskFull", instance = "db-1", severity = "warning"),
            alert(instance = "web-1"),
            alert(instance = "web-2", state = AlertState.SILENCED),
            alert(name = "New", instance = "db-1", severity = null, state = AlertState.UNPROCESSED),
        )

    @Test
    fun `groups by name with the worst group first`() =
        runTest {
            assertEquals(
                listOf("InstanceDown" to 2, "DiskFull" to 1, "New" to 1),
                open()
                    .content()
                    .groups
                    .map { it.labels[NAME_LABEL] to it.alerts.size },
            )
        }

    @Test
    fun `each filter hides the other alerts, but the summary counts all active ones`() =
        runTest {
            val viewModel = open()
            mapOf(
                ListChoice().withState(StateChoice.ACTIVE) to
                    setOf("InstanceDown-web-1", "DiskFull-db-1", "New-db-1"),
                ListChoice().withState(StateChoice.SILENCED) to setOf("InstanceDown-web-2"),
                ListChoice().withSeverity(AlertSeverity.WARNING) to setOf("DiskFull-db-1"),
                ListChoice().withReceiver("nobody") to emptySet(),
                ListChoice().withMatcher(matcher(name = "instance", pattern = "db.*")) to
                    setOf("DiskFull-db-1", "New-db-1"),
            ).forEach { (choice, expected) ->
                viewModel.choose(choice)
                settle()
                val content = viewModel.content()
                val shown =
                    content.groups
                        .flatMap { it.alerts }
                        .map { it.fingerprint.value }
                assertEquals(expected, shown.toSet())
                assertEquals(
                    mapOf(AlertSeverity.CRITICAL to 1, AlertSeverity.WARNING to 1, AlertSeverity.OTHER to 1),
                    content.summary,
                )
            }
        }

    @Test
    fun `the app gets the filter and the number of the active alerts that pass it`() =
        runTest {
            val viewModel = open()
            assertEquals(ShownAlerts(active = 3, filter = AlertFilter()), viewModel.state.value.shown())

            val choice = ListChoice().withMatcher(matcher(name = "instance", pattern = "web.*"))
            viewModel.choose(choice)
            settle()

            assertEquals(ShownAlerts(active = 1, filter = choice.filter), viewModel.state.value.shown())
        }

    @Test
    fun `the grouping and the filters survive the end of the process`() =
        runTest {
            val saved = SavedStateHandle()
            val choice =
                ListChoice(groupBy = listOf("job", "instance"))
                    .withState(StateChoice.INHIBITED)
                    .withSeverity(AlertSeverity.CRITICAL)
                    .withReceiver("on-call")
                    .withMatcher(matcher(name = "job", pattern = "n.*"))
            open(saved).choose(choice)

            assertEquals(choice, open(saved).content().choice)
        }

    @Test
    fun `a new alert appears without an action of the user`() =
        runTest {
            val viewModel = open()
            bench.source.alerts += alert(name = "Fresh")
            settle(30.seconds)

            assertTrue(
                viewModel
                    .content()
                    .groups
                    .any { it.labels[NAME_LABEL] == "Fresh" },
            )
        }

    @Test
    fun `a silence from another place is in the list at once`() =
        runTest {
            val viewModel = open()
            bench.source.alerts += alert(name = "Fresh")

            bench.changes.add()
            settle()

            assertTrue(viewModel.content().groups.any { it.labels[NAME_LABEL] == "Fresh" })
        }

    @Test
    fun `a failed refresh keeps the list and says why, until the next one works`() =
        runTest {
            val viewModel = open()
            bench.source.error = StackError.Unreachable
            viewModel.refresh()
            settle()
            assertEquals(
                StackError.Unreachable,
                viewModel
                    .content()
                    .loaded
                    .single()
                    .problem,
            )
            assertEquals(
                3,
                viewModel.content().groups.size,
            )
            assertFalse(
                viewModel
                    .content()
                    .loaded
                    .single()
                    .isRefreshing,
            )

            bench.source.error = null
            settle(30.seconds)
            assertEquals(
                null,
                viewModel
                    .content()
                    .loaded
                    .single()
                    .problem,
            )
        }

    @Test
    fun `without a server the kept alerts come with their time and their silences`() =
        runTest {
            val readAt = NOW - Duration.ofHours(4)
            val alerts = listOf(alert().silencedBy(silence()))
            bench.store.write(PROFILE, KeptEntry(KEPT_ALERTS, "alertmanager", Dated(alerts, readAt)))
            bench.store.write(PROFILE, KeptEntry(KEPT_SILENCES, "alertmanager", Dated(listOf(silence()), readAt)))
            bench.source.error = StackError.Unreachable
            bench.silences.error = StackError.Unreachable

            val loaded = open().content().loaded.single()
            assertEquals(alerts, loaded.alerts)
            assertEquals(mapOf(silence().id to silence()), loaded.silences)
            assertEquals(DataTime(readAt, isOutdated = true), loaded.time)
            assertEquals(StackError.Unreachable, loaded.problem)
        }

    @Test
    fun `the message of an outage stays while the list loads again`() =
        runTest {
            val viewModel = open()
            bench.source.error = StackError.Unreachable
            settle(30.seconds)
            val problems = mutableListOf<StackError?>()
            backgroundScope.launch {
                viewModel.state.collect { problems += (it as AlertListState.Content).loaded.single().problem }
            }
            settle(90.seconds)

            assertEquals(setOf<StackError?>(StackError.Unreachable), problems.toSet())
        }

    @Test
    fun `another network loads the list at once`() =
        runTest {
            val viewModel = open()
            bench.source.error = StackError.Unreachable
            settle(30.seconds)
            bench.source.error = null
            bench.network.change(NetworkState.CONNECTED)
            settle(2.seconds)

            assertEquals(
                null,
                viewModel
                    .content()
                    .loaded
                    .single()
                    .problem,
            )
        }

    @Test
    fun `alerts without their silences are still shown`() =
        runTest {
            bench.silences.error = StackError.Server(status = 500, message = null)
            val content = open().content()

            assertEquals(3, content.groups.size)
            assertEquals(StackError.Server(status = 500, message = null), content.loaded.single().problem)
            assertEquals("the alerts are current", DataTime(NOW), content.loaded.single().time)
        }

    @Test
    fun `an ended session hides the list, and the login loads it again`() =
        runTest {
            val viewModel = open()
            bench.source.error = StackError.SignedOut
            bench.sessions.setState(PROFILE.id, SessionState.SignedOut)
            settle()
            assertEquals(AlertListState.Failed(StackError.SignedOut), viewModel.state.value)

            bench.source.error = null
            bench.sessions.setState(PROFILE.id, SIGNED_IN)
            settle()
            assertEquals(
                3,
                viewModel.content().groups.size,
            )
        }

    @Test
    fun `the next user sees no alert and no silence of the user before`() =
        runTest {
            bench.silences.silences += silence()
            val viewModel = open()
            bench.sessions.setState(PROFILE.id, signedInAs("other"))
            settle()
            viewModel.refresh()
            settle()
            assertEquals(AlertListState.NoProfile, viewModel.state.value)

            bench.silences.error = StackError.Unreachable
            assertEquals(
                emptyMap<Any, Any>(),
                open()
                    .content()
                    .loaded
                    .single()
                    .silences,
            )
        }

    @Test
    fun `starts with the filter of the key`() =
        runTest {
            val filter = AlertFilter(severities = setOf(AlertSeverity.WARNING))
            val list = bench.list(filter = filter).also { show(it.state) }

            assertEquals(ShownAlerts(active = 1, filter = filter), list.state.value.shown())
        }

    @Test
    fun `a missing profile and a missing Alertmanager are not errors`() =
        runTest {
            val noProfile = AlertBench(profile = null).list()
            val noAlertmanager = AlertBench(profile = SAMPLE_PROFILE).list()
            show(noProfile.state)
            show(noAlertmanager.state)

            assertEquals(AlertListState.NoProfile, noProfile.state.value)
            assertEquals(AlertListState.NoAlertmanager, noAlertmanager.state.value)
        }

    private fun TestScope.open(saved: SavedStateHandle = SavedStateHandle()) = bench.list(saved).also { show(it.state) }

    private fun AlertListViewModel.content() = state.value as AlertListState.Content
}
