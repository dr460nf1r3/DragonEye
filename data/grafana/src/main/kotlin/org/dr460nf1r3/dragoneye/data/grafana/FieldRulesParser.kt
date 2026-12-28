package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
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
        return matchersOf(override.group("matcher")).map { FieldRules.Override(it, options) }
    }

    // An override has `custom.lineWidth` where the defaults have `lineWidth` in the object `custom`.
    private fun nested(properties: Map<String, JsonElement>): JsonObject {
        val (custom, common) = properties.entries.partition { it.key.startsWith("$CUSTOM.") }
        val inner = custom.associate { (id, value) -> id.removePrefix("$CUSTOM.") to value }
        return JsonObject(common.associate { it.toPair() } + (CUSTOM to JsonObject(inner)))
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
            cell = cellStyle(options.group(CUSTOM)),
            visibility = visibilityOf(options.group(CUSTOM)),
            hasOwnRange = options.flag("fieldMinMax"),
        )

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
