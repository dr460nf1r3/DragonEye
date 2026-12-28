package org.dr460nf1r3.dragoneye.feature.logs.read

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.LogSettingsStore
import org.dr460nf1r3.dragoneye.core.logs.run.LogResult
import org.dr460nf1r3.dragoneye.core.logs.run.LogRuns
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.queryview.QueryPeriods
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

/** Reads the lines for a draft with the settings of the user. */
internal class LogReader
    @Inject
    constructor(
        private val runs: LogRuns,
        private val periods: QueryPeriods,
        private val store: LogSettingsStore,
        private val clock: Clock,
    ) {
        private var limit = LogQuery.DEFAULT_LIMIT
        val result: StateFlow<LogResult> = runs.result
        val settings: Flow<LogSettings> = store.settings

        /** The time of the last run. The rows leave out the date of this day. */
        var ranAt: Instant = clock.instant()
            private set

        /** Call it before the first run, so that run has the limit of the user. */
        suspend fun prepare() {
            limit = store.settings.first().limit
        }

        /** The next run uses a new limit. */
        suspend fun change(settings: LogSettings): Outcome<Unit> {
            val written = store.save(settings)
            if (written is Outcome.Success) limit = settings.limit
            return written
        }

        fun rangeOf(window: TimeWindow): TimeRange = periods.rangeOf(window)

        fun run(
            scope: CoroutineScope,
            profile: Profile,
            source: String,
            draft: LogDraft,
        ) {
            ranAt = clock.instant()
            val query =
                LogQuery(
                    source = source,
                    expression = draft.expression,
                    range = rangeOf(draft.window),
                    limit = limit,
                )
            runs.start(scope, profile, query)
        }

        fun loadOlder(scope: CoroutineScope) {
            runs.loadOlder(scope)
        }

        fun stop() {
            runs.stop()
        }

        fun forget() {
            runs.forget()
        }
    }
