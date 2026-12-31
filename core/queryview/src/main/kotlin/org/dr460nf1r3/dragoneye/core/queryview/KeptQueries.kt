package org.dr460nf1r3.dragoneye.core.queryview

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import org.dr460nf1r3.dragoneye.core.model.FormOrigin
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PrefilledWrites
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

/** Writes the queries of one screen into the log, and tells what the user must know about it. */
public class KeptQueries
    @Inject
    constructor(
        private val logs: QueryLogStore,
        private val clock: Clock,
        private val prefilled: PrefilledWrites,
    ) {
        private val current = MutableStateFlow<KeptNotice?>(null)

        public fun state(profile: ProfileId): Flow<KeptState> =
            combine(logs.log(profile), current) { log, notice ->
                KeptState(savedNames = log.saved.map { it.name }.toSet(), notice = notice)
            }

        /**
         * The [entry] adds the query to the log with the time of this run. Without a session the run has no answer, and
         * the screen says why, so there is no second message.
         */
        public suspend fun addRun(
            profile: ProfileId,
            entry: QueryLog.(ranAt: Instant) -> QueryLog,
        ) {
            val now = clock.instant()
            val written = logs.update(profile) { it.entry(now) }
            val error = (written as? Outcome.Failure)?.error
            if (error != null && error != StackError.SignedOut) current.value = KeptNotice.NotKept(error)
        }

        /**
         * The [entry] saves the query with the trimmed name. It replaces a query with the same name, so the screen asks
         * before. The [origin] is that of the query, if it is from another place.
         */
        public suspend fun save(
            profile: ProfileId,
            name: String,
            origin: FormOrigin? = null,
            entry: QueryLog.(name: String) -> QueryLog,
        ) {
            val trimmed = name.trim()
            current.value =
                when (val written = prefilled.write(origin) { logs.update(profile) { it.entry(trimmed) } }) {
                    is Outcome.Success -> KeptNotice.Saved(trimmed)
                    is Outcome.Failure -> KeptNotice.NotKept(written.error)
                }
        }

        /** The phone could not keep something else that belongs to the queries, for example a setting. */
        public fun tell(error: StackError) {
            current.value = KeptNotice.NotKept(error)
        }

        public fun forget() {
            current.value = null
        }
    }
