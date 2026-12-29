package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable

/**
 * Finds the UID for a reference to a data source. Grafana does not convert an old dashboard, so a reference can also be
 * a name, or null for the default data source. The [variableTypes] have the type of each variable for a data source.
 */
internal class DataSourceNames(
    private val sources: List<DataSource>,
    private val variableTypes: Map<String, String> = emptyMap(),
) {
    /** Empty if there is no default data source, or if the user cannot read the list. */
    val default: String = sources.find { it.isDefault }?.uid.orEmpty()

    /** Only the data sources that have an interval in their settings. */
    val scrapeIntervals: Map<String, String> =
        sources.mapNotNull { source -> source.scrapeInterval?.let { source.uid to it } }.toMap()

    /** The type of each data source, by its UID. */
    val types: Map<String, String> = sources.associate { it.uid to it.type }

    /** Null if [reference] does not name a data source. A reference that is not in the list stays as it is. */
    fun uidOf(reference: JsonElement?): String? =
        when (reference) {
            is JsonPrimitive -> reference.contentOrNull?.let(::uidOf)
            is JsonObject -> reference.filledText("uid")?.let(::uidOf) ?: reference.text("type")?.let(::uidOfType)
            is JsonArray, null -> null
        }

    fun uidOf(name: String): String =
        when {
            name == "default" -> default
            sources.any { it.uid == name } -> name
            else -> sources.find { it.name == name }?.uid ?: name
        }

    /** Null for a data source that the user cannot see. */
    fun typeOf(uid: String): String? =
        sources.find { it.uid == uid }?.type ?: VARIABLE.find(uid)?.let { variableTypes[it.groupValues[1]] }

    /** Null if the settings of the data source do not have it. */
    fun maxLinesOf(uid: String): Int? = sources.find { it.uid == uid }?.maxLines

    fun with(variables: List<Variable>): DataSourceNames =
        DataSourceNames(
            sources,
            variables.filterIsInstance<Variable.DataSource>().associate { it.name to it.sourceType },
        )

    private fun uidOfType(type: String): String? = sources.filter { it.type == type }.maxByOrNull { it.isDefault }?.uid

    private companion object {
        val VARIABLE = Regex("""^(?:\$\{?|\[\[)([A-Za-z0-9_]+)""")
    }
}
