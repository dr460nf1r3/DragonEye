package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus.State
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.alerts.SilenceTarget
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.alerts.restore
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.SilenceRules
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.stack.StackAlert
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.temporal.ChronoUnit

/** Each test uses an alert of its own. */
class AlertmanagerStackTest {
    private val profile = TestStack.profile
    private val clock = Clock.systemUTC()
    private val drafts = SilenceDrafts(clock)
    private val alert = StackAlert(mapOf("severity" to "critical", "job" to "test"))

    @Test
    fun `each role reads the alerts, the groups, the receivers and the status`() =
        runTest {
            alert.fire()
            StackUser.entries.forEach { user ->
                val source = ProxyAlertSource(StackHttp(user), ParserThreads())

                val found = eventually(read = { source.find() }) { it.state == AlertState.ACTIVE }
                val group = eventually(read = { source.findGroup() }) { it.receiver == "default" }

                assertEquals(AlertSeverity.CRITICAL, found.severity)
                assertEquals(mapOf("alertname" to alert.name), group.labels)
                assertTrue("default" in source.receivers(profile).value())
                val status = source.status(profile).value()
                assertEquals(State.DISABLED, status.cluster.state)
                assertTrue("${status.startedAt}", status.startedAt < clock.instant())
            }
        }

    @Test
    fun `an operator acknowledges, extends and undoes`() =
        runTest {
            alert.fire()
            listOf(StackUser.DRAGON, StackUser.EDITOR).forEach { user ->
                val source = ProxyAlertSource(StackHttp(user), ParserThreads())
                val silences = ProxySilenceControl(StackHttp(user), ParserThreads())
                val firing = eventually(read = { source.find() }) { it.state == AlertState.ACTIVE }

                val draft = acknowledgementOf(firing, listOf(firing), creator = "Dragön")
                val submission = RemoteControl(source, silences).submit(profile, draft, isConfirmed = false).value()
                val id = (submission as Submission.Saved).id

                val silenced = eventually(read = { source.find() }) { it.state == AlertState.SILENCED }
                assertEquals(listOf(id), silenced.silencedBy)
                val created = silences.get(id)
                assertEquals(SilenceState.ACTIVE, created.state)
                assertEquals("Dragön", created.creator)
                assertTrue(created.isAcknowledgement)

                val extended = silences.save(profile, drafts.extend(created, by = Duration.ofHours(1))).value()
                assertEquals("Alertmanager changes the end of an active silence in place", id, extended)
                assertEquals(created.end + Duration.ofHours(1), silences.get(id).end)

                silences.expire(profile, id).value()
                assertEquals(SilenceState.EXPIRED, silences.get(id).state)
                assertEquals("A second tap is not an error", Outcome.Success(Unit), silences.expire(profile, id))
            }
        }

    @Test
    fun `an operator moves the start of a pending silence and undoes it`() =
        runTest {
            val control = ProxySilenceControl(StackHttp(StackUser.EDITOR), ParserThreads())
            val start = clock.instant().truncatedTo(ChronoUnit.SECONDS) + Duration.ofHours(1)
            val draft = draft("later").copy(start = start, end = start + Duration.ofHours(1))
            val pending = control.get(control.save(profile, draft).value())
            assertEquals(SilenceState.PENDING to start, pending.state to pending.start)

            val later = pending.toDraft().copy(start = start + Duration.ofMinutes(30))
            assertEquals("A pending silence keeps its ID", pending.id, control.save(profile, later).value())
            assertEquals(pending.id, control.restore(profile, pending).value())
            assertEquals(pending, control.get(pending.id))

            val now = control.save(profile, pending.toDraft().copy(start = null)).value()
            assertEquals(SilenceState.ACTIVE, control.get(now).state)
            assertEquals("Alertmanager ends the old one", SilenceState.EXPIRED, control.get(pending.id).state)
            val restored = control.restore(profile, pending, replaced = now).value()
            assertEquals(SilenceState.PENDING to start, control.get(restored).run { state to this.start })
            listOf(now, restored).forEach { control.expire(profile, it).value() }
        }

    @Test
    fun `a Viewer cannot write and gets a typed error`() =
        runTest {
            val control = ProxySilenceControl(StackHttp(StackUser.VIEWER), ParserThreads())

            val save = control.save(profile, draft("a"))
            val expire = control.expire(profile, SilenceId("3b0a1b0e-0000-0000-0000-000000000000"))

            listOf(save, expire).forEach { answer ->
                assertTrue("$answer", (answer as? Outcome.Failure)?.error is StackError.Forbidden)
            }
            assertTrue(control.silences(profile) is Outcome.Success)
        }

    @Test
    fun `an operator sees why the server refuses a silence`() =
        runTest {
            val control = ProxySilenceControl(StackHttp(StackUser.EDITOR), ParserThreads())

            val past = control.save(profile, draft("a").copy(end = clock.instant() - Duration.ofHours(1)))
            val unknown = control.expire(profile, SilenceId("3b0a1b0e-0000-0000-0000-000000000000"))

            val reason = ((past as Outcome.Failure).error as StackError.Server).message.orEmpty()
            assertTrue(reason, "end time" in reason)
            assertEquals(Outcome.Failure(StackError.NotFound), unknown)
        }

    /** The number in the confirmation must be the number of alerts that Alertmanager then silences. */
    @Test
    fun `counts a pattern as Alertmanager does`() =
        runTest {
            alert.fire()
            val source = ProxyAlertSource(StackHttp(StackUser.EDITOR), ParserThreads())
            val silences = ProxySilenceControl(StackHttp(StackUser.EDITOR), ParserThreads())
            eventually(read = { source.find() }) { it.state == AlertState.ACTIVE }
            val matcher = LabelMatcher(name = "alertname", value = "x|${alert.name.dropLast(1)}.", LIKE)
            val absent = LabelMatcher(name = "zone", value = ".+", LabelMatcher.Operation.NOT_MATCHES)

            val control = RemoteControl(source, silences)
            val pattern = draft("a").copy(matchers = listOf(matcher, absent))
            val careful = profile.copy(silenceRules = SilenceRules(confirmationLimit = 0))
            assertEquals(
                Submission.NeedsConfirmation(alerts = 1),
                control.submit(careful, pattern, isConfirmed = false).value(),
            )

            val saved = control.submit(profile, pattern, isConfirmed = true).value() as Submission.Saved
            val silenced = eventually(read = { source.find() }) { it.state == AlertState.SILENCED }
            assertEquals(listOf(saved.id), silenced.silencedBy)
            silences.expire(profile, saved.id).value()
        }

    @Test
    fun `a silence for one alert leaves out an alert with the same labels and more`() =
        runTest {
            val wider =
                StackAlert(mapOf("severity" to "critical", "job" to "test", "zone" to "a"), name = alert.name)
            alert.fire()
            wider.fire()
            val source = ProxyAlertSource(StackHttp(StackUser.EDITOR), ParserThreads())
            val silences = ProxySilenceControl(StackHttp(StackUser.EDITOR), ParserThreads())
            val firing = eventually(read = { source.findAll() }) { it.size == 2 }
            val selected = firing.single { "zone" !in it.labels }

            val draft = acknowledgementOf(selected, firing, creator = "Dragon")
            val submission = RemoteControl(source, silences).submit(profile, draft, isConfirmed = false).value()
            val id = (submission as Submission.Saved).id

            val onlySelected = mapOf(null to AlertState.SILENCED, "a" to AlertState.ACTIVE)
            assertEquals(onlySelected, source.statesByZone { AlertState.SILENCED in it.values })
            val created = silences.get(id)
            assertEquals(draft.matchers.toSet(), created.matchers.toSet())
            assertTrue(created.isAcknowledgement)

            assertEquals(id, silences.save(profile, drafts.extend(created, by = Duration.ofHours(1))).value())
            assertEquals(created.matchers.toSet(), silences.get(id).matchers.toSet())
            assertEquals(id, silences.restore(profile, created).value())
            assertEquals(created.end, silences.get(id).end)
            assertEquals(onlySelected, source.statesByZone { AlertState.SILENCED in it.values })

            silences.expire(profile, id).value()
            source.statesByZone { AlertState.SILENCED !in it.values }
        }

    private fun acknowledgementOf(
        alert: Alert,
        firing: List<Alert>,
        creator: String,
    ) = checkNotNull(drafts.acknowledge(SilenceTarget(listOf(alert), firing), creator, profile.silenceRules))

    private suspend fun ProxyAlertSource.statesByZone(isDone: (Map<String?, AlertState>) -> Boolean) =
        eventually(read = { findAll().associate { it.labels["zone"] to it.state } }, condition = isDone)

    private fun draft(value: String) =
        SilenceDraft(
            matchers = listOf(LabelMatcher(name = "alertname", value = value)),
            end = clock.instant() + Duration.ofMinutes(1),
            creator = "Dragon",
            comment = "Test",
        )

    private fun Alert.isTheAlert() = labels["alertname"] == alert.name

    private suspend fun ProxyAlertSource.findAll() = alerts(profile).value().filter { it.isTheAlert() }

    private suspend fun ProxyAlertSource.find() = findAll().firstOrNull()

    private suspend fun ProxyAlertSource.findGroup() =
        groups(profile).value().find { group -> group.alerts.any { it.isTheAlert() } }

    private suspend fun ProxySilenceControl.get(id: SilenceId): Silence =
        silences(profile).value().single { it.id == id }

    private fun <T> Outcome<T>.value(): T =
        (this as? Outcome.Success)?.value ?: throw AssertionError("The call gave $this")

    private companion object {
        val LIKE = LabelMatcher.Operation.MATCHES
    }
}
