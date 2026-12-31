package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.ACTIVE_STATES
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.alerts.matches
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.SilenceRules
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

class NotificationActionsTest {
    private val source = FakeAlertSource()
    private val silences = FakeSilenceControl()
    private var user: Outcome<String> = Outcome.Success("Dragon")
    private val actions = NotificationActions(source, silences, CLOCK) { user }
    private val disk = alert("Disk")

    @Test
    fun `acknowledges the alert as the user and can take it back`() =
        runTest {
            source.alerts += listOf(disk, alert("Web"))

            val result = run(NotificationAction.ACKNOWLEDGE, "Disk") as ActionResult.Done

            val draft = silences.saved.single()
            assertEquals(disk.labels, draft.matchers.associate { it.name to it.value })
            assertEquals("Dragon", draft.creator)
            assertTrue(draft.comment.startsWith("ACK!"))
            assertEquals(NOW + Duration.ofMinutes(30), draft.end)

            assertEquals(ActionResult.TakenBack, actions.undo(SAMPLE_PROFILE, result.silence))
            assertEquals(SilenceState.EXPIRED, silences.silences.single().state)
        }

    @Test
    fun `follows the silence rules of the profile`() =
        runTest {
            source.alerts += disk
            val rules = SilenceRules(acknowledgementMinutes = 5, confirmationLimit = 0)
            val short = SAMPLE_PROFILE.copy(silenceRules = rules.copy(confirmationLimit = 1))
            val disks = setOf(disk.fingerprint)

            val careful = SAMPLE_PROFILE.copy(silenceRules = rules)
            assertEquals(ActionResult.OpenApp, actions.run(careful, NotificationAction.ACKNOWLEDGE, disks))
            actions.run(short, NotificationAction.ACKNOWLEDGE, disks)

            assertEquals(NOW + Duration.ofMinutes(5), silences.saved.single().end)
        }

    @Test
    fun `silences the group for one hour with the labels that it shares`() =
        runTest {
            source.alerts += listOf(disk, alert("Web"))

            run(NotificationAction.SILENCE_ONE_HOUR, "Disk", "Web")

            val draft = silences.saved.single()
            assertEquals(mapOf("severity" to "critical"), draft.matchers.associate { it.name to it.value })
            assertEquals(NOW + Duration.ofHours(1), draft.end)
            assertTrue(draft.comment.isNotBlank() && !draft.comment.startsWith("ACK!"))
        }

    /** The notification can be hours old. An alert that ended must not make the silence wider. */
    @Test
    fun `uses only the alerts that still fire`() =
        runTest {
            source.alerts += listOf(disk, alert("Web").copy(state = AlertState.SILENCED))

            run(NotificationAction.ACKNOWLEDGE, "Disk", "Web", "Gone")

            val silence = silences.saved.single()
            assertEquals(2, silence.matchers.size)
            assertEquals(ActionResult.NothingToDo(), run(NotificationAction.ACKNOWLEDGE, "Gone"))
        }

    /** The alert list also has a new alert among the active ones, before Alertmanager compared it with the silences. */
    @Test
    fun `acts on each active alert and says what the other ones are`() =
        runTest {
            val results =
                AlertState.entries.associateWith { state ->
                    source.alerts.clear()
                    source.alerts += disk.copy(state = state)
                    run(NotificationAction.ACKNOWLEDGE, "Disk")
                }

            assertEquals(ACTIVE_STATES, results.filterValues { it is ActionResult.Done }.keys)
            (AlertState.entries - ACTIVE_STATES).forEach { state ->
                assertEquals(ActionResult.NothingToDo(setOf(state)), results[state])
            }
        }

    @Test
    fun `opens the app when the action needs a decision`() =
        runTest {
            source.alerts += List(11) { alert("A$it") }
            assertEquals(ActionResult.OpenApp, run(NotificationAction.ACKNOWLEDGE, "A0", "A1"))

            source.alerts.clear()
            source.alerts += listOf(disk, alert("Web", severity = "warning"))
            assertEquals(ActionResult.OpenApp, run(NotificationAction.ACKNOWLEDGE, "Disk", "Web"))

            assertEquals(emptyList<SilenceDraft>(), silences.saved)
        }

    /** The other alert is in no group of the notification, so only the list of the server has it. */
    @Test
    fun `leaves out an alert with the labels of the only one and more`() =
        runTest {
            val wider = listOf("pod" to "a", "zone" to "b").map { disk.with(it) }
            source.alerts += wider + disk

            NotificationAction.entries.forEach { run(it, "Disk") }

            assertEquals(List(2) { listOf(disk) }, silences.saved.map { source.alerts.filter(it::matches) })
        }

    @Test
    fun `the last alert of a group that still fires is compared with the silenced ones`() =
        runTest {
            val silenced = disk.with("zone" to "b").copy(state = AlertState.SILENCED)
            source.alerts += listOf(disk, silenced)

            run(NotificationAction.ACKNOWLEDGE, "Disk", silenced.fingerprint.value)

            assertEquals(false, silences.saved.single().matches(silenced))
        }

    /** Only the app shows how many alerts a silence matches before it is saved. */
    @Test
    fun `opens the app when it cannot leave out another alert`() =
        runTest {
            source.alerts += listOf(disk, disk.copy(fingerprint = Fingerprint("Twin")))

            assertEquals(ActionResult.OpenApp, run(NotificationAction.ACKNOWLEDGE, "Disk"))
            assertEquals(emptyList<SilenceDraft>(), silences.saved)
        }

    @Test
    fun `saves nothing without the list of the alerts, and a second touch compares again`() =
        runTest {
            val wider = disk.with("zone" to "b")
            source.alerts += listOf(disk, wider)
            source.error = StackError.Unreachable
            assertEquals(ActionResult.Failed(StackError.Unreachable), run(NotificationAction.ACKNOWLEDGE, "Disk"))
            assertEquals(emptyList<SilenceDraft>(), silences.saved)

            source.error = null
            run(NotificationAction.ACKNOWLEDGE, "Disk")
            assertEquals(false, silences.saved.single().matches(wider))
        }

    @Test
    fun `gives the reason when it cannot write`() =
        runTest {
            source.alerts += disk
            silences.error = StackError.Forbidden("Viewer")
            assertEquals(
                ActionResult.Failed(StackError.Forbidden("Viewer")),
                run(NotificationAction.ACKNOWLEDGE, "Disk"),
            )

            user = Outcome.Failure(StackError.SignedOut)
            assertEquals(ActionResult.Failed(StackError.SignedOut), run(NotificationAction.ACKNOWLEDGE, "Disk"))

            source.error = StackError.Unreachable
            assertEquals(ActionResult.Failed(StackError.Unreachable), run(NotificationAction.ACKNOWLEDGE, "Disk"))
        }

    private fun Alert.with(label: Pair<String, String>) =
        copy(fingerprint = Fingerprint("${fingerprint.value}-${label.first}"), labels = labels + label)

    private suspend fun run(
        action: NotificationAction,
        vararg alerts: String,
    ) = actions.run(SAMPLE_PROFILE, action, alerts.mapTo(mutableSetOf(), ::Fingerprint))
}
