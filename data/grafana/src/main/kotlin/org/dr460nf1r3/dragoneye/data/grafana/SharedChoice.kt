package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.model.Outcome

internal const val SHARED_VARIABLES_ANNOTATION: String = "grafana.app/useCrossDashboardVariables"

private val REFERENCE = Regex("""^(?:\$\{?|\[\[)([A-Za-z0-9_]+)""")

/** Which shared variables a dashboard uses. A name of one scope also counts for the variable of the other. */
internal data class SharedChoice(
    val global: Names,
    val folder: Names,
) {
    val isEmpty: Boolean
        get() = listOf(global, folder).all { it == Names() }

    data class Names(
        val isAll: Boolean = false,
        val listed: Set<String> = emptySet(),
    )
}

/**
 * The chosen variables of [shared], and the data source variables that they need. A variable of the dashboard or of
 * the folder wins over a global one with the same name.
 *
 * Ported from `public/app/features/dashboard-scene/utils/crossDashboardVariablesSelection.ts` and
 * `public/app/features/dashboard-scene/utils/predefinedVariables.ts` of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun SharedChoice.pick(
    shared: SharedVariables,
    ownNames: Set<String>,
): List<JsonObject> {
    val folderNames = shared.folder.mapTo(mutableSetOf(), ::nameOf)
    val visible =
        shared.global.sortedBy(::nameOf).mapNotNull { variable ->
            (variable to global).takeUnless { nameOf(variable) in folderNames }
        }
    val available =
        (visible + shared.folder.sortedBy(::nameOf).map { it to folder }).filterNot { (it, _) ->
            nameOf(it) in ownNames
        }
    val names = global.listed + folder.listed
    val chosen = available.filter { (it, scope) -> scope.isAll || nameOf(it) in names }.map { it.first }
    val byName = available.associate { (it, _) -> nameOf(it) to it }
    val needed = chosen.flatMapTo(mutableSetOf()) { sourcesOf(it, byName) }
    return available.map { it.first }.filter { it in chosen || nameOf(it) in needed }
}

/** Null if the dashboard uses no shared variable, which is also true for a text that Grafana cannot read. */
internal fun sharedChoice(annotation: String?): SharedChoice? {
    val choice = annotation?.let { decode<JsonObject>(it, subject = "The annotation") } as? Outcome.Success
    val global = choice?.run { namesOf(value["global"]) }
    val folder = choice?.run { namesOf(value["folder"]) }
    return if (global == null || folder == null) null else SharedChoice(global, folder).takeUnless { it.isEmpty }
}

private fun namesOf(element: JsonElement?): SharedChoice.Names? {
    val names = (element as? JsonArray)?.map { name -> (name as? JsonPrimitive)?.takeIf { it.isString }?.content }
    return when {
        element == null || element == JsonPrimitive("none") -> SharedChoice.Names()
        element == JsonPrimitive("all") -> SharedChoice.Names(isAll = true)
        names == null || null in names -> null
        else -> SharedChoice.Names(listed = names.filterNotNull().toSet())
    }
}

private fun nameOf(variable: JsonObject): String = variable.group("spec").text("name").orEmpty()

// The names of the variables that give the data source of variable, directly or through another one.
private tailrec fun sourcesOf(
    variable: JsonObject,
    byName: Map<String, JsonObject>,
    found: Set<String> = emptySet(),
): Set<String> {
    val name = sourceVariable(variable)
    val source = name?.let(byName::get)
    return if (source == null || name in found) found else sourcesOf(source, byName, found + name)
}

private fun sourceVariable(variable: JsonObject): String? {
    val query = variable.group("spec").group("query")
    val source = listOf(query, variable).firstNotNullOfOrNull { it.group("datasource").text("name") }
    return source?.let { REFERENCE.find(it) }?.run { groupValues[1] }
}
