package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.core.query.log.withRun
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/** What each [QueryLogStore] does. The entries of the tests are the queries of the history. */
abstract class QueryLogStoreContract : OwnedStoreContract() {
    protected abstract val store: QueryLogStore

    override fun entries(profile: ProfileId): Flow<List<String>> =
        store.log(profile).map { log -> log.past.map { it.expression } }

    override suspend fun add(
        profile: ProfileId,
        entry: String,
    ): Outcome<Unit> = run(profile, entry)

    @Test
    fun `the history and the saved queries are apart`() =
        runTest {
            store.update(home) { it.withSaved("Up", ConsoleQuery("up")) }
            run(home, "down")

            assertEquals(listOf("down"), expressions(home))
            assertEquals(listOf("Up"), log(home).saved.map { it.name })
        }

    protected suspend fun run(
        profile: ProfileId,
        expression: String,
    ): Outcome<Unit> = store.update(profile) { it.withRun(ConsoleQuery(expression), Instant.EPOCH) }

    protected suspend fun expressions(profile: ProfileId): List<String> = entries(profile).first()

    protected suspend fun log(profile: ProfileId): QueryLog = store.log(profile).first()
}
