package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds

/** Reads the `fieldConfig` of a panel. */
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

    private fun optionsOf(options: JsonObject) =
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
            cell = cellOf(options.group(CUSTOM)),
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

    private fun cellOf(custom: JsonObject): CellStyle? {
        val coloring =
            custom.group("cellOptions").text("type")?.let { type ->
                when (type) {
                    "color-text" -> CellStyle.Coloring.TEXT
                    "color-background" -> CellStyle.Coloring.BACKGROUND
                    else -> CellStyle.Coloring.NONE
                }
            }
        val isHidden = custom.flag("hidden") ?: custom.group("hideFrom").flag("viz")
        return CellStyle(isHidden, coloring).takeUnless { it == CellStyle() }
    }
}
