package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.NOW
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.assistant.tool.TIME_MEANING
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolAnswer
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.PanelReader
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.selectionFrom
import org.dr460nf1r3.dragoneye.core.model.Profile

internal class ReadPanel(
    private val reader: PanelReader,
    private val moments: Moments,
) : Tool<ReadPanel.Input>(
        ToolName.READ_PANEL,
        Input.serializer(),
        "Reads the values that one panel of a dashboard shows, from any data source. find_dashboards gives the keys " +
            "of the panels and the values of the variables. A panel that can show log lines is not readable here.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        val window = input.from?.let { TimeWindow(from = it, to = input.to) }
        if (window != null) moments.periodOf(window)
        val key = PanelKey(input.panel)
        val target = StepTarget.Dashboard(input.dashboard, key, window)
        return PreparedCall("${input.dashboard} ${input.panel}", target) { read(profile, input, window) }
    }

    private suspend fun read(
        profile: Profile,
        input: Input,
        window: TimeWindow?,
    ): ToolAnswer {
        val chosen =
            OfferedValues(reader = reader, profile = profile, uid = input.dashboard, window = window)
                .choose(input.variables)
        val listed =
            chosen.panels.panels.find { it.panel.key.value == input.panel }
                ?: fail("There is no such panel. find_dashboards gives the keys.")
        val selection = listed.selectionFrom(chosen.selection)
        val outcome =
            reader.read(
                profile = profile,
                uid = input.dashboard,
                panel = listed.panel.key,
                selection = selection,
                window = window,
            )
        return textOf(outcome.orFail() ?: fail("The panel can show log lines or spans. Use query_logs instead."))
    }

    private fun textOf(reading: PanelReading): ToolAnswer {
        if (reading.data.items != null) {
            fail("The panel is a list of alerts, annotations, dashboards or news. Use the tool for them instead.")
        }
        val isTable = reading.panel.content is PanelContent.Table
        return FrameText(moments, reading.zone).answer(reading.data, isTable)
    }

    @Serializable
    data class Input(
        @Meaning("The UID of the dashboard.")
        val dashboard: String,
        @Meaning("The key of the panel.")
        val panel: String,
        @Meaning("""Values of variables, for example `{"job": ["node"]}`. A missing one has its default.""")
        val variables: Map<String, List<String>> = emptyMap(),
        @Meaning("$TIME_MEANING Without it, the panel has the period of the dashboard.")
        val from: String? = null,
        @Meaning(TIME_MEANING)
        val to: String = NOW,
    )
}
