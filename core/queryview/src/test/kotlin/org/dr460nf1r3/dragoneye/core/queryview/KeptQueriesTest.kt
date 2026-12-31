package org.dr460nf1r3.dragoneye.core.queryview

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.log.withLogRun
import org.dr460nf1r3.dragoneye.core.query.log.withSavedLogs
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrefilledWrites
import org.dr460nf1r3.dragoneye.testing.fakes.FakeQueryLogStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

private val NOW = Instant.parse("2026-12-27T14:30:00Z")

class KeptQueriesTest {
    private val store = FakeQueryLogStore()
    private val profile = SAMPLE_PROFILE.id
    private val kept = KeptQueries(store, Clock.fixed(NOW, ZoneOffset.UTC), FakePrefilledWrites())

    @Test
    fun `a run has its time and no message`() =
        runTest {
            kept.addRun(profile) { withLogRun("{}", it) }

            assertEquals(
                NOW,
                store
                    .log(profile)
                    .first()
                    .past
                    .single()
                    .ranAt,
            )
            assertNull(notice())
        }

    @Test
    fun `a saved query has a name without spaces around it`() =
        runTest {
            kept.save(profile, " Errors ") { withSavedLogs(name = it, expression = "{}") }

            assertEquals(
                KeptState(savedNames = setOf("Errors"), notice = KeptNotice.Saved("Errors")),
                kept.state(profile).first(),
            )
            kept.forget()
            assertNull(notice())
        }

    @Test
    fun `a full phone has a message for each kind of change`() =
        runTest {
            store.error = StackError.StorageFailed
            val notKept = KeptNotice.NotKept(StackError.StorageFailed)

            kept.addRun(profile) { withLogRun("{}", it) }
            assertEquals(notKept, notice())
            kept.forget()
            kept.save(profile, "Errors") { withSavedLogs(name = it, expression = "{}") }
            assertEquals(notKept, notice())
        }

    /** The answer of the run says it already. */
    @Test
    fun `without a session only a query that the user saves has a message`() =
        runTest {
            store.error = StackError.SignedOut

            kept.addRun(profile) { withLogRun("{}", it) }
            assertNull(notice())
            kept.save(profile, "Errors") { withSavedLogs(name = it, expression = "{}") }
            assertEquals(KeptNotice.NotKept(StackError.SignedOut), notice())
        }

    private suspend fun notice(): KeptNotice? = kept.state(profile).first().notice
}
