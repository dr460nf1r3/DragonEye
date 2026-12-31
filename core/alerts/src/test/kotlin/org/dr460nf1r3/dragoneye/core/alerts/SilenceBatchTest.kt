package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.SilenceRules
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceUnlock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

private val HOME = SAMPLE_PROFILE.copy(silenceRules = SilenceRules(confirmationLimit = 3))
private val WORK = HOME.copy(id = ProfileId("work"), silenceRules = SilenceRules(confirmationLimit = 1))
private val VIEWER = StackError.Forbidden("Viewer")
private val TOO_LONG = StackError.Server(status = 400, message = "too long")

/** One action makes a silence for each of several alerts. */
class SilenceBatchTest {
    private val home = Server()
    private val work = Server()
    private val appLock = FakeAppLockSettings()
    private val unlock = FakeDeviceUnlock()
    private val source =
        object : AlertSource by home.source {
            override suspend fun alerts(profile: Profile) = serverOf(profile).source.alerts(profile)
        }
    private val silences =
        object : SilenceControl {
            override suspend fun silences(profile: Profile) = serverOf(profile).silences.silences(profile)

            override suspend fun save(
                profile: Profile,
                draft: SilenceDraft,
            ) = serverOf(profile).save(profile, draft)

            override suspend fun expire(
                profile: Profile,
                id: SilenceId,
            ) = serverOf(profile).silences.expire(profile, id)
        }
    private val control = RemoteControl(source, silences, ConfirmationGuard(appLock, unlock))

    @Test
    fun `the alerts of all drafts count together, and an alert of two drafts counts once`() =
        runTest {
            home.source.alerts += nodes(4)
            val orders = List(3) { HOME.order("instance" to "$it") }

            assertEquals(3, saved(control.submitAll(orders, isConfirmed = false)).size)

            val all = orders + HOME.order("job" to "node")
            assertEquals(waitingFor(4), control.submitAll(all, isConfirmed = false))
            assertEquals("the question saves nothing", 3, home.silences.saved.size)
        }

    @Test
    fun `one profile over its limit asks once for the alerts of all, and one unlock confirms all`() =
        runTest {
            appLock.enabled.value = true
            home.source.alerts += nodes(1)
            work.source.alerts += nodes(2)
            val orders = listOf(HOME.order("job" to "node"), WORK.order("job" to "node"))

            assertEquals(waitingFor(3), control.submitAll(orders, isConfirmed = false))

            unlock.result = UnlockResult.Dismissed
            assertEquals(waitingFor(3, UnlockResult.Dismissed), control.submitAll(orders, isConfirmed = true))
            assertEquals(0, home.silences.saved.size + work.silences.saved.size)

            unlock.result = UnlockResult.Unlocked
            assertEquals(orders.toSet(), saved(control.submitAll(orders, isConfirmed = true)))
            assertEquals("one for each confirmation", 2, unlock.requests)
        }

    @Test
    fun `a profile whose alerts nobody can count saves nothing, and the other one saves`() =
        runTest {
            work.source.error = StackError.Unreachable
            val orders = listOf(HOME.order("job" to "node"), WORK.order("job" to "node"))

            val results = results(control.submitAll(orders, isConfirmed = false))

            assertEquals(Outcome.Failure(StackError.Unreachable), results[orders[1]])
            assertEquals(1, home.silences.saved.size)
            assertEquals(0, work.silences.saved.size)
        }

    @Test
    fun `an order that the server refuses stops no other one`() =
        runTest {
            home.refused += "1" to TOO_LONG
            val orders = List(3) { HOME.order("instance" to "$it") }

            val results = results(control.submitAll(orders, isConfirmed = false))

            assertEquals(Outcome.Failure(TOO_LONG), results[orders[1]])
            assertEquals(2, home.silences.saved.size)
        }

    @Test
    fun `an error that is the same for each silence comes once from the server`() =
        runTest {
            val errors =
                mapOf(
                    VIEWER to VIEWER,
                    StackError.Unreachable to StackError.Unreachable,
                    StackError.AnswerLost to StackError.Unreachable,
                )
            val orders = List(3) { HOME.order("instance" to "$it") }
            errors.forEach { (first, next) ->
                home.refused.clear()
                home.refused += "0" to first
                home.attempts = 0

                val results = results(control.submitAll(orders, isConfirmed = false))

                assertEquals(listOf(first, next, next).map { Outcome.Failure(it) }, orders.map(results::get))
                assertEquals("$first", 1, home.attempts)
            }
        }

    @Test
    fun `the undo expires each silence and says which one is left`() =
        runTest {
            val orders = listOf(HOME.order("job" to "node"), WORK.order("job" to "node"))
            val placed =
                results(control.submitAll(orders, isConfirmed = false)).map { (order, result) ->
                    PlacedSilence(order.profile, (result as Outcome.Success).value)
                }
            work.silences.expireError = StackError.Unreachable

            val undone = silences.expireAll(placed)

            assertEquals(
                listOf(Outcome.Success(Unit), Outcome.Failure(StackError.Unreachable)),
                placed.map(undone::get),
            )
            assertEquals(listOf(SilenceState.EXPIRED), home.silences.silences.map { it.state })
            assertEquals(listOf(SilenceState.ACTIVE), work.silences.silences.map { it.state })
        }

    private fun serverOf(profile: Profile) = if (profile.id == WORK.id) work else home

    private fun results(submission: BatchSubmission) = (submission as BatchSubmission.Ended).results

    private fun saved(submission: BatchSubmission) = results(submission).filterValues { it is Outcome.Success }.keys

    private fun waitingFor(
        alerts: Int,
        refusal: UnlockResult.Refused? = null,
    ) = BatchSubmission.Waiting(Submission.NeedsConfirmation(alerts, refusal))

    private fun Profile.order(label: Pair<String, String>) =
        SilenceOrder(
            profile = this,
            draft =
                SilenceDraft(
                    matchers = listOf(label.first equalTo label.second),
                    end = NOW.plusSeconds(60),
                    creator = "Dragon",
                    comment = "Work",
                ),
        )

    private fun nodes(count: Int) = List(count) { alert("job" to "node", "instance" to "$it") }

    /** An Alertmanager that refuses the silences for the values in [refused]. */
    private class Server {
        val source = FakeAlertSource()
        val silences = FakeSilenceControl()
        val refused = mutableMapOf<String, StackError>()
        var attempts = 0

        suspend fun save(
            profile: Profile,
            draft: SilenceDraft,
        ): Outcome<SilenceId> {
            attempts++
            return refused[draft.matchers.single().value]?.let { Outcome.Failure(it) } ?: silences.save(profile, draft)
        }
    }
}
