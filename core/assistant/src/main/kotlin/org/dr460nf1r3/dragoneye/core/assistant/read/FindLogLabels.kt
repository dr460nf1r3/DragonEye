package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.tool.LAST_DAY
import org.dr460nf1r3.dragoneye.core.assistant.tool.Listing
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.NOW
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.TIME_MEANING
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.periodOf
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.model.Profile

internal class FindLogLabels(
    private val logs: LogSource,
    private val moments: Moments,
) : Tool<FindLogLabels.Input>(
        ToolName.FIND_LOG_LABELS,
        Input.serializer(),
        "Gives the names of the labels of the log streams, or with `label` the values of this label.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        val source = profile.lokiUid ?: fail("The profile has no Loki.")
        val range = moments.periodOf(TimeWindow(from = input.from, to = NOW))
        return PreparedCall(listOfNotNull(input.label, input.selector).joinToString()) {
            if (input.label == null) {
                val names =
                    logs
                        .labelNames(profile = profile, source = source, range = range, selector = input.selector)
                        .orFail()
                Listing<String>(ResultSize.Unit.LABELS, line = ::shortLine).answer(names)
            } else {
                val values =
                    logs.labelValues(
                        profile = profile,
                        source = source,
                        label = input.label,
                        range = range,
                        selector = input.selector,
                    )
                Listing<String>(ResultSize.Unit.VALUES, line = ::shortLine).answer(values.orFail())
            }
        }
    }

    @Serializable
    data class Input(
        @Meaning("The name of a label, for example `job`.")
        val label: String? = null,
        @Meaning("Only streams that this selector selects, for example `{job=\"node\"}`.")
        val selector: String? = null,
        @Meaning("Only streams since this time. $TIME_MEANING")
        val from: String = LAST_DAY,
    )
}
