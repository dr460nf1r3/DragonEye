package org.dr460nf1r3.dragoneye.feature.logs.screen

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState
import org.dr460nf1r3.dragoneye.core.logs.run.LogResult
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.queryview.KeptQueries
import org.dr460nf1r3.dragoneye.feature.logs.editor.LabelChoices
import org.dr460nf1r3.dragoneye.feature.logs.editor.LabelSearch
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDrafts
import org.dr460nf1r3.dragoneye.feature.logs.editor.builder
import org.dr460nf1r3.dragoneye.feature.logs.read.LinkedLabels
import org.dr460nf1r3.dragoneye.feature.logs.read.LogReader

/** Puts the parts of the screen together. */
internal class LogStates(
    private val drafts: LogDrafts,
    private val reader: LogReader,
    private val labels: LabelSearch,
    private val kept: KeptQueries,
    private val linked: LinkedLabels,
) {
    fun statesOf(session: LogSession?): Flow<LogsState> =
        when {
            session == null -> flowOf(LogsState.Loading)
            session.profile == null -> flowOf(LogsState.NoProfile)
            session.source == null -> flowOf(LogsState.NoSource)
            else -> linked.state.flatMapLatest { if (it == null) open(session.profile) else flowOf(it) }
        }

    private fun open(profile: Profile): Flow<LogsState> {
        val editor =
            combine(
                flow = drafts.query,
                flow2 = reader.result,
                flow3 = reader.settings,
                flow4 = labels.choices,
                flow5 = reader.live,
                transform = ::editorState,
            )
        return combine(editor, kept.state(profile.id), reader.numbers) { state, kept, numbers ->
            state.copy(kept = kept, isForNumbers = numbers == state.draft.expression)
        }
    }

    private fun editorState(
        draft: LogDraft,
        result: LogResult,
        settings: LogSettings,
        choices: LabelChoices,
        live: LiveState,
    ) = LogsState.Open(
        draft = draft,
        builder = draft.builder(),
        period = reader.rangeOf(draft.window),
        ranAt = reader.ranAt,
        result = result,
        live = live,
        settings = settings,
        choices = choices,
    )
}
