package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.kept.FeedReading
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isFreshAt
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.silences.navigation.ShownSilences
import java.time.Instant

@Immutable
internal sealed interface SilenceListState {
    data object Loading : SilenceListState

    data object NoProfile : SilenceListState

    data object NoAlertmanager : SilenceListState

    data class Failed(
        val error: StackError,
    ) : SilenceListState

    data class Content(
        val sections: List<SilenceSection>,
        val time: DataTime,
        /** The silences that ended by the clock of the phone. The server possibly has another end for them. */
        val assumedEnds: Set<SilenceId> = emptySet(),
        val isRefreshing: Boolean = false,
        /** Why the last refresh did not work. */
        val problem: StackError? = null,
        val notice: SilenceNotice? = null,
        val question: ExtensionQuestion? = null,
    ) : SilenceListState
}

internal fun FeedReading<List<Silence>>.toState(now: Instant): SilenceListState {
    val known = last ?: return problem?.let(SilenceListState::Failed) ?: SilenceListState.Loading
    val isCurrent = problem == null && known.readAt.isFreshAt(now)
    val shown = if (isCurrent) known.value else known.value.map { it.withStateAt(now) }
    val ended = known.value.zip(shown).filter { (before, after) -> after.isOver && !before.isOver }
    return SilenceListState.Content(
        sections = shown.inSections(),
        time = DataTime(known.readAt, isOutdated = problem != null),
        assumedEnds = ended.mapTo(mutableSetOf()) { (silence, _) -> silence.id },
        isRefreshing = isLoading,
        problem = problem,
    )
}

private val Silence.isOver get() = state == SilenceState.EXPIRED

private fun Silence.withStateAt(now: Instant): Silence =
    copy(
        state =
            when {
                isOver || end <= now -> SilenceState.EXPIRED
                start > now -> SilenceState.PENDING
                else -> SilenceState.ACTIVE
            },
    )

internal fun SilenceListState.shown(): ShownSilences? =
    (this as? SilenceListState.Content)?.run {
        ShownSilences(sections.filter { it.state == SilenceState.ACTIVE }.sumOf { it.silences.size })
    }
