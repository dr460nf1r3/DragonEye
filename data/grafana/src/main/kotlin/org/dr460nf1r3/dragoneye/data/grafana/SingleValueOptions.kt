package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.GaugeBar
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Gauge
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.TextMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions

private val ORIENTATIONS = mapOf("horizontal" to Orientation.HORIZONTAL, "vertical" to Orientation.VERTICAL)

private val TEXT_MODES =
    mapOf(
        "value" to TextMode.VALUE,
        "value_and_name" to TextMode.VALUE_AND_NAME,
        "name" to TextMode.NAME,
        "none" to TextMode.NONE,
    )

private val COLOR_MODES =
    mapOf(
        "none" to Stat.ColorMode.NONE,
        "background" to Stat.ColorMode.BACKGROUND,
        "background_solid" to Stat.ColorMode.BACKGROUND_SOLID,
    )

private val PERCENT_CHANGE_COLORS =
    mapOf(
        "inverted" to Stat.PercentChangeColor.INVERTED,
        "same_as_value" to Stat.PercentChangeColor.SAME_AS_VALUE,
    )

private val ENDPOINTS = mapOf("glow" to GaugeBar.Endpoint.GLOW, "none" to GaugeBar.Endpoint.NONE)

private val NAME_PLACEMENTS =
    mapOf(
        "top" to BarGauge.NamePlacement.TOP,
        "left" to BarGauge.NamePlacement.LEFT,
        "hidden" to BarGauge.NamePlacement.HIDDEN,
    )

internal fun statOf(
    reduce: ReduceOptions,
    options: JsonObject,
): Stat =
    Stat(
        reduce = reduce,
        orientation = orientationOf(options),
        textMode = textModeOf(options),
        colorMode = COLOR_MODES[options.text("colorMode")] ?: Stat.ColorMode.VALUE,
        hasSparkline = options.text("graphMode") != "none",
        percentChange = percentChangeOf(options),
        isCentered = options.text("justifyMode") == "center",
        hasWideLayout = options.flag("wideLayout") != false,
    )

private fun percentChangeOf(options: JsonObject): Stat.PercentChangeColor? =
    if (options.flag("showPercentChange") == true) {
        PERCENT_CHANGE_COLORS[options.text("percentChangeColorMode")] ?: Stat.PercentChangeColor.STANDARD
    } else {
        null
    }

internal fun gaugeOf(
    reduce: ReduceOptions,
    panel: JsonObject,
): Gauge {
    val options = panel.group("options")
    return Gauge(
        reduce = reduce,
        orientation = orientationOf(options),
        hasThresholdMarkers = hasThresholdMarkers(panel),
        hasThresholdLabels = options.flag("showThresholdLabels") == true,
        isCircle = options.text("shape") == "circle",
        bar = gaugeBarOf(options, hasGradient = !panel.isOldGauge),
        textMode = textModeOf(options),
        neutral = options.number("neutral"),
        hasSparkline = options.flag("sparkline") != false && !panel.isOldGauge,
    )
}

private fun gaugeBarOf(
    options: JsonObject,
    hasGradient: Boolean,
): GaugeBar {
    val default = GaugeBar()
    return GaugeBar(
        widthFactor = options.number("barWidthFactor") ?: default.widthFactor,
        isRounded = options.text("barShape") == "rounded",
        segments = options.whole("segmentCount") ?: default.segments,
        segmentSpacing = options.number("segmentSpacing") ?: default.segmentSpacing,
        endpoint = ENDPOINTS[options.text("endpointMarker")] ?: default.endpoint,
        hasGradient = hasGradient && options.group("effects").flag("gradient") != false,
    )
}

internal fun barGaugeOf(
    reduce: ReduceOptions,
    options: JsonObject,
): BarGauge =
    BarGauge(
        reduce = reduce,
        orientation = orientationOf(options),
        displayMode = barDisplayMode(options.text("displayMode")),
        valueMode = barValueMode(options.text("valueMode")) ?: BarGauge.ValueMode.COLOR,
        namePlacement = NAME_PLACEMENTS[options.text("namePlacement")] ?: BarGauge.NamePlacement.AUTO,
        hasUnfilledArea = options.flag("showUnfilled") != false,
        textMode = textModeOf(options),
    )

internal fun barDisplayMode(name: String?): BarGauge.DisplayMode =
    when (name) {
        "basic" -> BarGauge.DisplayMode.BASIC
        "lcd" -> BarGauge.DisplayMode.LCD
        else -> BarGauge.DisplayMode.GRADIENT
    }

/** Null if the option is not set, because a panel and a cell have different defaults. */
internal fun barValueMode(name: String?): BarGauge.ValueMode? =
    when (name) {
        "color" -> BarGauge.ValueMode.COLOR
        "text" -> BarGauge.ValueMode.TEXT
        "hidden" -> BarGauge.ValueMode.HIDDEN
        else -> null
    }

private fun textModeOf(options: JsonObject) = TEXT_MODES[options.text("textMode")] ?: TextMode.AUTO

private fun orientationOf(options: JsonObject) = ORIENTATIONS[options.text("orientation")] ?: Orientation.AUTO
