package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.tool.Listing
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolAnswer
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.hasFreeQueries
import org.dr460nf1r3.dragoneye.core.model.Profile

internal class ListDataSources(
    private val catalog: DashboardCatalog,
) : Tool<ListDataSources.Input>(
        ToolName.LIST_DATA_SOURCES,
        Input.serializer(),
        "Lists the data sources of Grafana that query_data_source accepts, with their UID and their type.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall = PreparedCall { list(profile) }

    private suspend fun list(profile: Profile): ToolAnswer {
        val (open, refused) = catalog.dataSources(profile).orFail().partition { it.hasFreeQueries }
        val note =
            "${refused.size} more data sources are not in this list, because the app sends no free query to their type."
        return Listing<DataSource>(ResultSize.Unit.DATA_SOURCES, line = ::lineOf)
            .answer(open, listOfNotNull(note.takeIf { refused.isNotEmpty() }))
    }

    private fun lineOf(source: DataSource): String {
        val default = if (source.isDefault) " default" else ""
        return "- uid=${shortLine(source.uid)} type=${source.type} ${shortLine(source.name)}$default"
    }

    @Serializable
    data object Input
}
