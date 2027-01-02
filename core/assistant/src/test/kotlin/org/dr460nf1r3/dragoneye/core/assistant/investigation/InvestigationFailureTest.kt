package org.dr460nf1r3.dragoneye.core.assistant.investigation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.CONNECTION
import org.dr460nf1r3.dragoneye.core.assistant.NOW
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.call
import org.dr460nf1r3.dragoneye.core.assistant.finished
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.InvestigationEnd
import org.dr460nf1r3.dragoneye.core.notify.InvestigationProblem
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState.Failed
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState.Running
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState.Waiting
import org.dr460nf1r3.dragoneye.core.notify.Verdict
import org.dr460nf1r3.dragoneye.testing.fakes.startSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

@OptIn(ExperimentalCoroutinesApi::class)
class InvestigationFailureTest {
    private val again = InvestigationEnd.Again()
    private val running = Running(NOW)

    @Test
    fun `a fault that can go away waits for the next attempt, and the last one says the reason`() =
        runTest {
            mapOf(
                ModelFailure.Unreachable to (InvestigationProblem.UNREACHABLE to again),
                ModelFailure.Interrupted to (InvestigationProblem.UNREACHABLE to again),
                ModelFailure.Server(503, "Busy") to (InvestigationProblem.SERVER_FAILED to again),
                ModelFailure.LimitReached(null) to (InvestigationProblem.LIMIT_REACHED to again),
                ModelFailure.LimitReached(120) to
                    (InvestigationProblem.LIMIT_REACHED to InvestigationEnd.Again(Duration.ofMinutes(2))),
            ).forEach { (failure, expected) ->
                val (problem, end) = expected
                val bench = benchWith(this, failure)

                assertEquals("$failure", end, bench.run())
                assertEquals("$failure", Waiting, bench.state())
                assertEquals("$failure", listOf(running, null), bench.lines())

                assertEquals("$failure", InvestigationEnd.Done, bench.run(isLastAttempt = true))
                assertEquals("$failure", Failed(problem), bench.state())
                assertEquals("$failure", Failed(problem), bench.lines().last())
            }
        }

    @Test
    fun `each other fault says the reason at once`() =
        runTest {
            mapOf(
                ModelFailure.KeyRefused to InvestigationProblem.KEY_REFUSED,
                ModelFailure.Refused("No") to InvestigationProblem.REFUSED,
                ModelFailure.LimitReached(121) to InvestigationProblem.LIMIT_REACHED,
                ModelFailure.NotFound("No model") to InvestigationProblem.SERVER_FAILED,
                ModelFailure.Server(400, "Bad") to InvestigationProblem.SERVER_FAILED,
                ModelFailure.UntrustedCertificate to InvestigationProblem.SERVER_FAILED,
                ModelFailure.ConversationTooLong to InvestigationProblem.SERVER_FAILED,
                ModelFailure.Redirected to InvestigationProblem.SERVER_FAILED,
                ModelFailure.NoTools to InvestigationProblem.SERVER_FAILED,
                ModelFailure.Unreadable to InvestigationProblem.SERVER_FAILED,
            ).forEach { (failure, problem) ->
                val bench = benchWith(this, failure)

                assertEquals("$failure", InvestigationEnd.Done, bench.run())
                assertEquals("$failure", listOf(running, Failed(problem)), bench.lines())
                assertEquals("No chat without an answer", 0, bench.chats().size)
                assertNull(bench.investigation()?.chat)
            }
        }

    @Test
    fun `an attempt ends after 3 minutes and keeps what the model found`() =
        runTest {
            val bench = bench(this)
            bench.model.answers(finished("I look.", call(ToolName.LIST_ALERTS)))
            bench.model.answers { flow { awaitCancellation() } }
            val start = currentTime

            assertEquals(InvestigationEnd.Done, bench.run())

            assertEquals(Duration.ofMinutes(3).toMillis(), currentTime - start)
            assertEquals(Failed(InvestigationProblem.TOOK_TOO_LONG), bench.state())
            val chat = bench.chats().single()
            assertEquals(chat.id.value, bench.investigation()?.chat)
        }

    @Test
    fun `an attempt ends after 10 rounds of tools`() =
        runTest {
            val bench = bench(this)
            bench.model.answers(finished("Again.", call(ToolName.LIST_ALERTS)))

            bench.run()

            assertEquals(10, bench.model.requests.size)
            assertEquals(Failed(InvestigationProblem.TOOK_TOO_LONG), bench.state())
        }

    /** The user would lose it, although only the text on the screen is not complete. */
    @Test
    fun `a verdict counts also if the connection breaks after it`() =
        runTest {
            val bench = bench(this)
            bench.model.answers(finished("", verdict()))
            bench.model.answers(ModelEvent.Failed(ModelFailure.Interrupted))

            assertEquals(InvestigationEnd.Done, bench.run())

            assertEquals(InvestigationState.Judged(Verdict(Verdict.Advice.STEP_IN, FULL_DISK), at = NOW), bench.state())
        }

    /** Android stops the work when the network goes. */
    @Test
    fun `a stop takes the line away, and the work can start again`() =
        runTest {
            val bench = bench(this)
            bench.model.answers { flow { awaitCancellation() } }
            val run = launch { bench.run() }
            runCurrent()
            assertEquals(running, bench.state())

            run.cancelAndJoin()

            assertEquals(Waiting, bench.state())
            assertEquals(listOf(running, null), bench.lines())
            assertEquals(emptyList<Any>(), bench.chats())
            bench.judges()
            bench.run()
            assertTrue(bench.state() is InvestigationState.Judged)
        }

    @Test
    fun `another choice or another server during the work ends it with the reason`() =
        runTest {
            listOf<InvestigationBench.() -> Unit>(
                { assistant.settings.choices.value = mapOf(PROFILE.id to choice().copy(connection = null)) },
                {
                    val moved = CONNECTION.copy(address = "https://other.example.org")
                    assistant.settings.connections.value = listOf(moved)
                },
            ).forEach { change ->
                val bench = bench(this)
                bench.model.answers {
                    flow {
                        bench.change()
                        emit(finished("I look.", call(ToolName.LIST_ALERTS)))
                    }
                }

                assertEquals(InvestigationEnd.Done, bench.run())
                assertEquals(1, bench.model.requests.size)
                assertEquals(Failed(InvestigationProblem.TURNED_OFF), bench.state())
            }
        }

    @Test
    fun `the end of the group and another user stop the request and show nothing`() =
        runTest {
            listOf<suspend InvestigationBench.() -> Unit>(
                { store.updateState(PROFILE.id) { it.copy(groups = emptyMap()) } },
                { assistant.sessions.setState(PROFILE.id, SessionState.SignedOut) },
                { assistant.sessions.startSession(PROFILE.id, "kim") },
                { assistant.profiles.save(PROFILE.copy(grafanaUrl = "https://other.example.org")) },
                { assistant.profiles.delete(PROFILE.id) },
            ).forEachIndexed { index, change ->
                val bench = bench(this)
                bench.model.answers { flow { awaitCancellation() } }
                val run = launch { bench.run() }
                runCurrent()

                bench.change()
                runCurrent()

                assertTrue("$index", run.isCompleted)
                assertTrue("$index", bench.lines().none { it is Failed || it is InvestigationState.Judged })
                assertEquals("$index", emptyList<Any>(), bench.chats())
            }
        }

    @Test
    fun `a full storage does not hide the verdict`() =
        runTest {
            val bench = bench(this)
            bench.store.error = StackError.StorageFailed
            bench.assistant.chats.error = StackError.StorageFailed
            bench.judges()

            bench.run()

            assertTrue(bench.lines().last() is InvestigationState.Judged)
        }

    private fun InvestigationBench.choice() =
        assistant.settings.choices.value
            .getValue(PROFILE.id)

    private suspend fun bench(test: TestScope) = InvestigationBench(test).apply { queue() }

    private suspend fun benchWith(
        test: TestScope,
        failure: ModelFailure,
    ) = bench(test).apply { model.answers(ModelEvent.Failed(failure)) }
}
