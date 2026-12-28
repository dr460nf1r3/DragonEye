package org.dr460nf1r3.dragoneye.feature.query.console

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.core.query.log.withRun
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import java.time.Clock
import javax.inject.Inject

/** Writes the queries of the console into the log, and tells what the user must know about it. */
internal class KeptQueries
    @Inject
    constructor(
        private val logs: QueryLogStore,
        private val clock: Clock,
    ) {
        private val current = MutableStateFlow<ConsoleNotice?>(null)
        val notice: StateFlow<ConsoleNotice?> = current.asStateFlow()

        fun log(profile: ProfileId): Flow<QueryLog> = logs.log(profile)

        /** Without a session the history has no owner. The result of the run already tells the user to sign in. */
        suspend fun addRun(
            profile: ProfileId,
            query: ConsoleQuery,
        ) {
            val now = clock.instant()
            val written = logs.update(profile) { it.withRun(query, now) }
            val error = (written as? Outcome.Failure)?.error
            if (error != null && error != StackError.SignedOut) current.value = ConsoleNotice.NotKept(error)
        }

        suspend fun save(
            profile: ProfileId,
            name: String,
            query: ConsoleQuery,
        ) {
            current.value =
                when (val written = logs.update(profile) { it.withSaved(name, query) }) {
                    is Outcome.Success -> ConsoleNotice.Saved(name.trim())
                    is Outcome.Failure -> ConsoleNotice.NotKept(written.error)
                }
        }

        fun forget() {
            current.value = null
        }
    }
