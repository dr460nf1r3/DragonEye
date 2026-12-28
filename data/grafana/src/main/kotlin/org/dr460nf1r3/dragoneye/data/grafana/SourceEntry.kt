package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource

private const val BUILT_IN = "datasource"

/** A data source in the list of Grafana or in its settings, which also have the built-in ones. */
@Serializable
internal data class SourceEntry(
    val uid: String? = null,
    val name: String,
    val type: String,
    val isDefault: Boolean = false,
    val jsonData: JsonObject? = null,
) {
    /** Null for a data source that Grafana has without a configuration, for example the mixed one. */
    fun toDataSource(): DataSource? =
        uid?.takeUnless { type == BUILT_IN }?.let { uid ->
            DataSource(
                uid = uid,
                name = name,
                type = type,
                isDefault = isDefault,
                scrapeInterval = jsonData?.filledText("timeInterval"),
                maxLines = jsonData?.filledText("maxLines")?.toIntOrNull()?.takeIf { it > 0 },
            )
        }
}
