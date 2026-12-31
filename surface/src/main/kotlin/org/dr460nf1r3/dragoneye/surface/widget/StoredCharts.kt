package org.dr460nf1r3.dragoneye.surface.widget

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.surface.StoredChart
import java.time.ZoneId

// A query can give NaN and infinite numbers, which JSON does not have.
private val FORMAT =
    Json {
        allowSpecialFloatingPointValues = true
        ignoreUnknownKeys = true
    }

@Serializable
private data class ChartContent(
    val panel: Panel,
    val data: PanelData,
    val range: TimeRange,
    val zone: String,
)

/** The numbers of the chart and the rules to draw them, without the queries and the other texts of the panel. */
internal fun PanelReading.toStored(): StoredChart {
    val drawn =
        panel.copy(
            description = null,
            targets = emptyList(),
            fields = panel.fields.withoutLinks(),
            transformations = emptyList(),
            conditions = null,
            links = emptyList(),
        )
    val content =
        ChartContent(panel = drawn, data = data.copy(errors = emptyMap()), range = range, zone = zone.id)
    return StoredChart(FORMAT.encodeToString(ChartContent.serializer(), content))
}

/** Null if another version of the app stored the chart in a format that this one does not have. */
internal fun StoredChart.reading(): PanelReading? =
    try {
        FORMAT
            .decodeFromString(ChartContent.serializer(), text)
            .run { PanelReading(panel = panel, data = data, zone = ZoneId.of(zone), range = range) }
    } catch (_: IllegalArgumentException) {
        null
    }

private fun FieldRules.withoutLinks() =
    FieldRules(
        defaults = defaults.withoutLinks(),
        overrides = overrides.map { it.copy(options = it.options.withoutLinks()) },
    )

private fun FieldOptions.withoutLinks() = copy(links = null)
