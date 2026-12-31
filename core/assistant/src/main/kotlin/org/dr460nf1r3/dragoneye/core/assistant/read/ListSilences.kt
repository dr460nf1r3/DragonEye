package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.note
import org.dr460nf1r3.dragoneye.core.assistant.tool.Listing
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.model.Profile

internal class ListSilences(
    private val silences: SilenceControl,
    private val moments: Moments,
) : Tool<ListSilences.Input>(
        ToolName.LIST_SILENCES,
        Input.serializer(),
        "Lists the silences with their ID, matchers, period, creator and comment. An acknowledgement of an alert is " +
            "a short silence whose comment starts with `ACK!`.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall =
        PreparedCall(input.states.joinToString(), StepTarget.Silences) {
            val found = silences.silences(profile).orFail().filter { it.state in input.states }
            Listing<Silence>(ResultSize.Unit.SILENCES, line = moments::lineOf)
                .answer(found.sortedBy { it.end }, listOf(moments.note()))
        }

    @Serializable
    data class Input(
        @Meaning("Only silences with one of these states.")
        val states: Set<SilenceState> = setOf(SilenceState.ACTIVE, SilenceState.PENDING),
    )
}
