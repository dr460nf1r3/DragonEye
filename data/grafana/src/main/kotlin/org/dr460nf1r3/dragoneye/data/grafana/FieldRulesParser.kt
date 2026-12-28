package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.fields.matcherOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds

/** Reads the `fieldConfig` of a panel and the `config` of a field in the answer of a data source. */
internal object FieldRulesParser {
    private const val CUSTOM = "custom"

    fun parse(fieldConfig: JsonObject): FieldRules =
        FieldRules(
            defaults = optionsOf(fieldConfig.group("defaults")),
            overrides = fieldConfig.groups("overrides").flatMap(::overridesOf),
        )

    private fun overridesOf(override: JsonObject): List<FieldRules.Override> {
        val properties =
            override.groups("properties").associate { it.text("id").orEmpty() to (it["value"] ?: JsonNull) }
        val options = optionsOf(nested(properties))
        return listOfNotNull(matcherOf(override.group("matcher"))?.let { FieldRules.Override(withTime(it), options) })
    }

    // Grafana saves such a matcher when the user isolates a series in the legend. A graph without its time column
    // would be empty.
    private fun withTime(matcher: Matcher): Matcher =
        if (matcher is Matcher.ByNames && matcher.isExcluding) matcher.copy(names = matcher.names + "Time") else matcher

    // An override has `custom.pointSize.min` where the defaults have objects inside each other.
    private fun nested(properties: Map<String, JsonElement>): JsonObject {
        val (deep, flat) = properties.entries.partition { '.' in it.key }
        val whole = flat.associate { it.toPair() }
        val groups = deep.groupBy({ it.key.substringBefore('.') }, { it.key.substringAfter('.') to it.value })
        return JsonObject(
            whole +
                groups.mapValues { (name, inner) -> JsonObject(JsonObject(whole).group(name) + nested(inner.toMap())) },
        )
    }

    fun optionsOf(options: JsonObject) =
        FieldOptions(
            unit = options.filledText("unit"),
            decimals = options.whole("decimals"),
            min = options.number("min"),
            max = options.number("max"),
            thresholds = thresholdsOf(options.group("thresholds")),
            mappings = if ("mappings" in options) options.groups("mappings").flatMap(::valueMappings) else null,
            displayName = options.filledText("displayName"),
            noValue = options.filledText("noValue"),
            color = colorOf(options.group("color")),
            graph = graphStyle(options.group(CUSTOM)),
            points = pointStyle(options.group(CUSTOM)),
            cell = cellStyle(options.group(CUSTOM)),
            visibility = visibilityOf(options.group(CUSTOM)),
            hasOwnRange = options.flag("fieldMinMax"),
            links = if ("links" in options) options.groups("links").mapNotNull(::linkOf) else null,
        )

    private fun linkOf(link: JsonObject): DataLink? =
        link.filledText("url")?.let { DataLink(title = link.text("title").orEmpty(), url = it) }

    private fun thresholdsOf(thresholds: JsonObject): Thresholds? {
        val steps =
            thresholds.groups("steps").mapNotNull { step ->
                step.text("color")?.let { Thresholds.Step(step.number("value"), it) }
            }
        val isPercentage = thresholds.text("mode") == "percentage"
        val mode = if (isPercentage) Thresholds.Mode.PERCENTAGE else Thresholds.Mode.ABSOLUTE
        return if (steps.isEmpty()) null else Thresholds(mode, steps)
    }

    private fun colorOf(color: JsonObject) =
        color.filledText("mode")?.let { FieldColor(mode = it, fixed = color.filledText("fixedColor")) }

    private fun visibilityOf(custom: JsonObject): FieldVisibility? {
        val places = custom.group("hideFrom")
        val visibility =
            FieldVisibility(
                isHidden = custom.flag("hidden") ?: places.flag("viz"),
                isHiddenInLegend = places.flag("legend"),
                isHiddenInTooltip = places.flag("tooltip"),
            )
        return visibility.takeUnless { it == FieldVisibility() }
    }
}
