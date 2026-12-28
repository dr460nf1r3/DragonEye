package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The operator of a filter that is not a filter, but the label of a group. */
internal const val GROUP_OPERATOR: String = "groupBy"

/** The name that a link of before the change has for the groups. */
internal const val OLD_GROUP_NAME: String = "groupByName"

private const val TYPE = "type"
private const val FILTERS = "filters"

/**
 * Moves each group-by variable into the ad hoc filters of the same data source, and leaves it out without such filters.
 *
 * Ported from `public/app/features/dashboard-scene/serialization/groupByMigration.ts` of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
internal fun withMergedGroups(variables: List<JsonObject>): List<JsonObject> {
    val (groups, others) = variables.partition { it.text(TYPE) == "groupby" }
    val bySource = groups.associateBy(::sourceName)
    return others.map { variable ->
        val group = if (variable.text(TYPE) == "adhoc") bySource[sourceName(variable)] else null
        group?.let { variable.with(it) } ?: variable
    }
}

private fun sourceName(variable: JsonObject): String? =
    variable.group("datasource").text("uid") ?: variable.text("datasource")

private fun JsonObject.with(group: JsonObject): JsonObject {
    val labels = group.group("defaultValue").texts("value") + group.group("current").texts("value")
    val groups =
        (labels.toSet() - "").map { label ->
            JsonObject(mapOf("key" to JsonPrimitive(label), "operator" to JsonPrimitive(GROUP_OPERATOR)))
        }
    val changes =
        mapOf(
            "enableGroupBy" to JsonPrimitive(value = true),
            FILTERS to JsonArray(groups(FILTERS) + groups),
            OLD_GROUP_NAME to JsonPrimitive(group.text("name")),
        )
    return JsonObject(this + changes)
}
