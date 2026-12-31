package org.dr460nf1r3.dragoneye.feature.logs.screen

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState
import org.dr460nf1r3.dragoneye.core.logs.run.LogResult
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.queryview.KeptState
import org.dr460nf1r3.dragoneye.feature.logs.editor.LabelChoices
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft
import org.dr460nf1r3.dragoneye.feature.logs.navigation.ShownLogs
import java.time.Instant

@Immutable
internal sealed interface LogsState {
    data object Loading : LogsState

    data object NoProfile : LogsState

    /** The profile has no Loki data source. */
    data object NoSource : LogsState

    /** Loki did not say which labels it has, so the link has no query yet. */
    data class Failed(
        val error: StackError,
    ) : LogsState

    /** Loki has none of the labels of the link, which have these [names]. */
    data class NoLabels(
        val names: List<String>,
    ) : LogsState

    data class Open(
        /** What the editor shows. The result can be from another query. */
        val draft: LogDraft,
        /** The [draft] for the builder. Null if the builder cannot show it. */
        val builder: BuilderQuery?,
        /** Of the [draft] at the current time. */
        val period: TimeRange,
        /** When the last query ran. */
        val ranAt: Instant,
        val result: LogResult = LogResult(),
        val live: LiveState = LiveState(),
        val settings: LogSettings = LogSettings(),
        val choices: LabelChoices = LabelChoices(),
        val kept: KeptState = KeptState(),
        /** The user ran the [draft], and it gives numbers instead of lines. */
        val isForNumbers: Boolean = false,
    ) : LogsState
}

/** Null for an empty editor. */
internal fun LogsState.shown(): ShownLogs? =
    (this as? LogsState.Open)?.draft?.takeIf { it.expression.isNotBlank() }?.run { ShownLogs(expression, window) }

/** Another user or the end of a session empties the screen, so it says without a run why Grafana has no answer. */
internal fun LogsState.signedOut(): LogsState =
    if (this is LogsState.Open && result == LogResult()) {
        copy(result = LogResult(problem = StackError.SignedOut))
    } else {
        this
    }
