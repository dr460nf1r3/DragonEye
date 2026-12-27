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
    ) : PanelContent {
        public enum class TextMode { AUTO, VALUE, VALUE_AND_NAME, NAME, NONE }

        public enum class ColorMode { NONE, VALUE, BACKGROUND }
    }

    @Serializable
    public data class Gauge(
        val reduce: ReduceOptions,
        val orientation: Orientation,
        val hasThresholdMarkers: Boolean,
        val hasThresholdLabels: Boolean,
    ) : PanelContent

    @Serializable
    public data class BarGauge(
        val reduce: ReduceOptions,
        val orientation: Orientation,
        val displayMode: DisplayMode,
    ) : PanelContent {
        public enum class DisplayMode { BASIC, GRADIENT, LCD }
    }

    @Serializable
    public data class Table(
        val hasHeader: Boolean,
        val sort: List<Sort>,
    ) : PanelContent {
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
    ) : PanelContent {
        public enum class ValueVisibility { AUTO, ALWAYS, NEVER }
    }

    /** The app shows a placeholder with the name of the type. */
    @Serializable
    public data class Unsupported(
        val typeName: String,
    ) : PanelContent

    public enum class Orientation { AUTO, HORIZONTAL, VERTICAL }
}
