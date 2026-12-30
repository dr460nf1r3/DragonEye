package org.dr460nf1r3.dragoneye.feature.logs.read

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.LogSettingsStore
import org.dr460nf1r3.dragoneye.core.logs.run.LiveRuns
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState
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
        private val tail: LiveRuns,
        private val periods: QueryPeriods,
        private val store: LogSettingsStore,
        private val clock: Clock,
    ) {
        val result: StateFlow<LogResult> = runs.result
        val live: StateFlow<LiveState> = tail.state
        val settings: Flow<LogSettings> = store.settings
        private val refused = MutableStateFlow<String?>(null)

        /** The last query, if it gives numbers. Loki would calculate them only for an error. */
        val numbers: StateFlow<String?> = refused.asStateFlow()

        /** The time of the last run. The rows leave out the date of this day. */
        var ranAt: Instant = clock.instant()
            private set

        /** The next run of each log screen uses a new limit. */
        suspend fun change(change: (LogSettings) -> LogSettings): Outcome<Unit> = store.update(change)

        fun rangeOf(window: TimeWindow): TimeRange = periods.rangeOf(window)

        /** True if no new line can be in the [window]. */
        fun isOver(window: TimeWindow): Boolean {
            val now = clock.instant()
            return rangeOf(window).end < now
        }

        /** With [isLive], the new lines follow after the lines of the period. */
        fun run(
            scope: CoroutineScope,
            profile: Profile,
            source: String,
            draft: LogDraft,
            isLive: Boolean = false,
        ) {
            refused.value = null
            ranAt = clock.instant()
            val range = rangeOf(draft.window)
            val query =
                suspend {
                    LogQuery(
                        source = source,
                        expression = draft.expression,
                        range = range,
                        limit = store.settings.first().limit,
                    )
                }
            tail.stop()
            if (isLive) tail.start(scope, profile, query) else runs.start(scope, profile, query)
        }

        fun refuse(numbers: String) {
            refused.value = numbers
        }

        fun loadOlder(scope: CoroutineScope) {
            runs.loadOlder(scope)
        }

        fun stop() {
            tail.stop()
        }

        fun follow(isAtNewest: Boolean) {
            tail.follow(isAtNewest)
        }

        fun show(isVisible: Boolean) {
            tail.show(isVisible)
        }

        fun forget() {
            refused.value = null
            tail.forget()
        }
    }
