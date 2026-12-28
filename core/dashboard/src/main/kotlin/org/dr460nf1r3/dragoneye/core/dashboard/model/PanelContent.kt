package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The type of a panel with the options that only this type has. */
@Serializable
public sealed interface PanelContent {
    @Serializable
    public data class TimeSeries(
        val legend: LegendOptions,
    ) : PanelContent

    @Serializable
    public data class Stat(
        val reduce: ReduceOptions,
        val orientation: Orientation,
        val textMode: TextMode,
        val colorMode: ColorMode,
        val hasSparkline: Boolean,
        /** Null if the panel does not show how much the value changed. */
        val percentChange: PercentChangeColor? = null,
        val isCentered: Boolean = false,
        /** The name is next to the value if the panel is wide enough. */
        val hasWideLayout: Boolean = true,
    ) : PanelContent {
        public enum class ColorMode { NONE, VALUE, BACKGROUND, BACKGROUND_SOLID }

        /** An increase is green, red or has the color of the value. */
        public enum class PercentChangeColor { STANDARD, INVERTED, SAME_AS_VALUE }
    }

    @Serializable
    public data class Gauge(
        val reduce: ReduceOptions,
        val orientation: Orientation,
        val hasThresholdMarkers: Boolean,
        val hasThresholdLabels: Boolean,
        val isCircle: Boolean = false,
        val bar: GaugeBar = GaugeBar(),
        val textMode: TextMode = TextMode.AUTO,
        /** The bar starts here and not at the minimum. */
        val neutral: Double? = null,
        val hasSparkline: Boolean = false,
    ) : PanelContent

    @Serializable
    public data class BarGauge(
        val reduce: ReduceOptions,
        val orientation: Orientation,
        val displayMode: DisplayMode,
        val valueMode: ValueMode = ValueMode.COLOR,
        val namePlacement: NamePlacement = NamePlacement.AUTO,
        val hasUnfilledArea: Boolean = true,
        val textMode: TextMode = TextMode.AUTO,
    ) : PanelContent {
        public enum class DisplayMode { BASIC, GRADIENT, LCD }

        /** The text has the color of the value or the color of a normal text. */
        public enum class ValueMode { COLOR, TEXT, HIDDEN }

        public enum class NamePlacement { AUTO, TOP, LEFT, HIDDEN }
    }

    @Serializable
    public data class Table(
        val hasHeader: Boolean,
        val sort: List<Sort>,
        val cellHeight: CellHeight = CellHeight.SMALL,
    ) : PanelContent {
        public enum class CellHeight { SMALL, MEDIUM, LARGE }

        @Serializable
        public data class Sort(
            val column: String,
            val isDescending: Boolean,
        )
    }

    @Serializable
    public data class Text(
        val format: Format,
        val content: String,
    ) : PanelContent {
        public enum class Format { MARKDOWN, HTML, CODE }
    }

    @Serializable
    public data class StateTimeline(
        val isMergingEqualValues: Boolean,
        val valueVisibility: ValueVisibility,
        val legend: LegendOptions,
        /** The part of a row that its states fill, from 0 to 1. */
        val rowHeight: Double = 0.9,
        val valueAlignment: ValueAlignment = ValueAlignment.LEFT,
    ) : PanelContent {
        public enum class ValueVisibility { AUTO, ALWAYS, NEVER }

        public enum class ValueAlignment { LEFT, CENTER, RIGHT }
    }

    /** The log lines of Loki. The names of the options are in `panels/logs/panelcfg.cue` of Grafana. */
    @Serializable
    public data class Logs(
        val hasTime: Boolean = false,
        val hasLevel: Boolean = true,
        val isWrapped: Boolean = false,
        val isNewestFirst: Boolean = true,
        /** A touch on a line opens all its labels and fields. */
        val hasDetails: Boolean = true,
    ) : PanelContent

    /** The app shows a placeholder with the name of the type. */
    @Serializable
    public data class Unsupported(
        val typeName: String,
        val reason: Reason = Reason.TYPE,
    ) : PanelContent {
        /** The app does not have the type, or it shows only the lines of Loki, or the profile has no Loki. */
        public enum class Reason { TYPE, LOG_SOURCE, NO_LOKI }
    }

    public enum class Orientation { AUTO, HORIZONTAL, VERTICAL }

    /** Whether a single value has its name. The type AUTO shows the names of several values. */
    public enum class TextMode { AUTO, VALUE, VALUE_AND_NAME, NAME, NONE }
}
