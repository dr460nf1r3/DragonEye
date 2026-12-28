package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState

/** The [silences] with the same [state]. */
@Immutable
internal data class SilenceSection(
    val state: SilenceState,
    val silences: List<Silence>,
)

private val SECTIONS = listOf(SilenceState.ACTIVE, SilenceState.PENDING, SilenceState.EXPIRED)

/** What the operator possibly must act on is first: the next end, the next start, and then the last end. */
internal fun List<Silence>.inSections(): List<SilenceSection> =
    SECTIONS
        .map { state -> SilenceSection(state, sortedWith(state.order).filter { it.state == state }) }
        .filter { it.silences.isNotEmpty() }

private val SilenceState.order: Comparator<Silence>
    get() =
        when (this) {
            SilenceState.ACTIVE -> compareBy(Silence::end)
            SilenceState.PENDING -> compareBy(Silence::start)
            SilenceState.EXPIRED -> compareByDescending(Silence::end)
        }
