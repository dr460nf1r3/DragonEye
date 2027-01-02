package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private const val ANNOTATIONS = "annotations"
private const val DATA_SOURCE = "datasource"
private const val CURRENT = "current"
private const val QUERY = "query"
private const val GROUP = "group"
private const val SPEC = "spec"

// A query of an old plugin is only a text, and the v2 form needs an object.
private const val TEXT_QUERY = "__legacyStringValue"

private val TYPES =
    mapOf(
        "QueryVariable" to "query",
        "CustomVariable" to "custom",
        "TextVariable" to "textbox",
        "ConstantVariable" to "constant",
        "DatasourceVariable" to "datasource",
        "IntervalVariable" to "interval",
        "SwitchVariable" to "switch",
        "GroupByVariable" to "groupby",
        "AdhocVariable" to "adhoc",
    )

// The position of each name is its number in the classic form.
private val NAMES =
    mapOf(
        "hide" to listOf("dontHide", "hideLabel", "hideVariable", "inControlsMenu"),
        "refresh" to listOf("never", "onDashboardLoad", "onTimeRangeChanged"),
        "sort" to
            listOf(
                "disabled",
                "alphabeticalAsc",
                "alphabeticalDesc",
                "numericalAsc",
                "numericalDesc",
                "alphabeticalCaseInsensitiveAsc",
                "alphabeticalCaseInsensitiveDesc",
                "naturalAsc",
                "naturalDesc",
            ),
    )

/** The settings of a dashboard in the v2 form, with the names that they have in the classic form. */
internal fun classicSettings(dashboard: JsonObject): JsonObject {
    val time = dashboard.group("timeSettings")
    return dashboard.with(
        "time" to time,
        "refresh" to time["autoRefresh"],
        "timezone" to time["timezone"],
        "weekStart" to time["weekStart"],
        "fiscalYearStartMonth" to time["fiscalYearStartMonth"],
    )
}

/** The variable of the v2 form as the classic form has it, so that one parser reads the options of both. */
internal fun classicVariable(variable: JsonObject): JsonObject {
    val spec = variable.group(SPEC)
    val kind = variable.text("kind").orEmpty()
    val query = spec.group(QUERY).takeIf { SPEC in it }
    val current = spec[CURRENT]
    val numbers =
        NAMES.mapValues { (name, values) ->
            spec
                .text(name)
                ?.let(values::indexOf)
                ?.takeIf { it >= 0 }
                ?.let(::JsonPrimitive)
        }
    val changes =
        mapOf(
            "type" to JsonPrimitive(TYPES[kind] ?: kind),
            DATA_SOURCE to sourceOf(query ?: variable),
            QUERY to (spec["pluginId"] ?: query?.queryText()),
            CURRENT to if (current is JsonPrimitive) JsonObject(mapOf("value" to current)) else null,
        )
    return spec.with(changes + numbers)
}

/** The annotation queries of both forms, as the classic form has them. */
internal fun classicAnnotationQueries(dashboard: JsonObject): List<JsonObject> =
    if (dashboard[ANNOTATIONS] is JsonArray) {
        dashboard.groups(ANNOTATIONS).map { classicAnnotationQuery(it.group(SPEC)) }
    } else {
        dashboard.group(ANNOTATIONS).groups("list")
    }

// An old plugin has its options outside of the query, and the v2 form has them in an object of their own.
private fun classicAnnotationQuery(spec: JsonObject): JsonObject {
    val query = spec.group(QUERY)
    return JsonObject(spec.group("legacyOptions") + spec).with(
        DATA_SOURCE to sourceOf(query),
        "target" to query.group(SPEC).takeIf { it.isNotEmpty() },
        "builtIn" to JsonPrimitive(1).takeIf { spec.flag("builtIn") == true },
    )
}

/** The panel of the v2 form as the classic form has it. The [repeat] is a part of the layout there. */
internal fun classicPanel(
    element: JsonObject,
    repeat: JsonObject,
): JsonObject {
    val spec = element.group(SPEC)
    val view = spec.group("vizConfig")
    val data = spec.group("data").group(SPEC)
    return JsonObject(spec + data.group("queryOptions")).with(
        "type" to view[GROUP],
        "options" to view.group(SPEC)["options"],
        "fieldConfig" to view.group(SPEC)["fieldConfig"],
        "targets" to JsonArray(data.groups("queries").map { classicQuery(it.group(SPEC)) }),
        "transformations" to JsonArray(data.groups("transformations").map(::classicTransformation)),
        "repeat" to repeat["value"],
        "repeatDirection" to repeat["direction"],
        "maxPerRow" to repeat["maxPerRow"],
    )
}

// The version v2beta1 has the ID in the options.
private fun classicTransformation(transformation: JsonObject): JsonObject {
    val spec = transformation.group(SPEC)
    return spec.with("id" to (transformation[GROUP] ?: spec["id"]))
}

private fun classicQuery(query: JsonObject): JsonObject {
    val data = query.group(QUERY)
    return data.group(SPEC).with(
        "refId" to query["refId"],
        "hide" to query["hidden"],
        DATA_SOURCE to sourceOf(data),
    )
}

private fun JsonObject.queryText(): JsonElement {
    val query = group(SPEC)
    return query[TEXT_QUERY] ?: query
}

private fun sourceOf(owner: JsonObject): JsonObject =
    JsonObject(emptyMap()).with("type" to owner[GROUP], "uid" to owner.group(DATA_SOURCE)["name"])

// A null leaves the value as it is.
private fun JsonObject.with(vararg changes: Pair<String, JsonElement?>): JsonObject = with(changes.toMap())

private fun JsonObject.with(changes: Map<String, JsonElement?>): JsonObject =
    JsonObject(this + changes.mapNotNull { (name, value) -> value?.let { name to it } })
