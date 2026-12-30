package org.dr460nf1r3.dragoneye.feature.query.log

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.withLogRun
import org.dr460nf1r3.dragoneye.core.query.log.withRun
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeQueryLogStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.own
import java.time.Instant

internal val HOME = SAMPLE_PROFILE
internal val WORK = SAMPLE_PROFILE.copy(id = ProfileId("work"), name = "Work")

private val START = Instant.parse("2026-12-26T14:00:00Z")

/** The view model on top of the fakes. Each run is one minute after the one before it. */
internal class QueryLogEnvironment(
    vararg profiles: Profile = arrayOf(HOME, WORK),
) {
    val sessions = FakeSessions()
    val profiles = FakeProfileStore(*profiles)
    val store = FakeQueryLogStore()
    private var runs = 0L

    fun open() = QueryLogViewModel(profiles.own(sessions), store)

    suspend fun run(
        expression: String,
        mode: ConsoleQuery.Mode = ConsoleQuery.Mode.TABLE,
        profile: ProfileId = HOME.id,
        language: QueryLanguage = QueryLanguage.PROMQL,
    ) {
        runs++
        val query = ConsoleQuery(expression, mode, language = language)
        store.update(profile) { it.withRun(query, START.plusSeconds(runs * 60)) }
    }

    suspend fun runLogs(expression: String) {
        runs++
        store.update(HOME.id) { it.withLogRun(expression, START.plusSeconds(runs * 60)) }
    }

    suspend fun save(
        name: String,
        expression: String,
        mode: ConsoleQuery.Mode = ConsoleQuery.Mode.TABLE,
    ) = store.update(HOME.id) { it.withSaved(name, ConsoleQuery(expression, mode)) }

    suspend fun log(profile: ProfileId = HOME.id): QueryLog = store.log(profile).first()
}
