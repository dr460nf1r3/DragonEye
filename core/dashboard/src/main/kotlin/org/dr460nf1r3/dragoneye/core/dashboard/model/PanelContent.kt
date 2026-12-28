package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The type of a panel with the options that only this type has. */
@Serializable
public sealed interface PanelContent {
    /** False for a type that draws something else than the result of its queries. */
    public val hasResult: Boolean get() = true

    /** A drawing on axes, or values. */
    @Serializable
    public sealed interface Chart : PanelContent

    /** A chart that has all of its drawing and its description in one place of `core:chart`. */
    @Serializable
    public sealed interface Plot : Chart

    /** A drawing on a plane, or a tree. */
    @Serializable
    public sealed interface Diagram : PanelContent

    /** Rows of text that can be opened. */
    @Serializable
    public sealed interface Listing : PanelContent

    /** The app shows a tile with the name of the type. */
    public sealed interface Tile : PanelContent {
        /** The ID that Grafana has, for example `geomap`. */
        public val typeName: String
    }

    @Serializable
    public data class TimeSeries(
        val legend: LegendOptions,
    ) : Chart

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
    ) : Chart {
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
    ) : Chart

    @Serializable
    public data class BarGauge(
        val reduce: ReduceOptions,
        val orientation: Orientation,
        val displayMode: DisplayMode,
        val valueMode: ValueMode = ValueMode.COLOR,
        val namePlacement: NamePlacement = NamePlacement.AUTO,
        val hasUnfilledArea: Boolean = true,
        val textMode: TextMode = TextMode.AUTO,
    ) : Chart {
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
    ) : Chart {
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
        override val hasResult: Boolean get() = false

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
        /** Null for a panel without pages. */
        val rowsPerPage: Int? = null,
    ) : Chart {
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
    ) : Listing

    /** A type that the app has no drawing for, and will not get one. */
    @Serializable
    public data class Unsupported(
        override val typeName: String,
        /** Null in a snapshot of a version that had fewer types. */
        val reason: Reason? = null,
    ) : Tile {
        override val hasResult: Boolean get() = false

        public enum class Reason {
            EXTERNAL_PLUGIN,

            /** The type shows the browser or a stream of the server, which has no use on a phone. */
            BROWSER_ONLY,

            /** The dashboard names a library panel that Grafana did not find. */
            NO_LIBRARY_PANEL,

            /** The web interface converts the options of an old version when it draws the panel. */
            OLD_OPTIONS,

            UNKNOWN_CALCULATION,

            /** The log lines are not from Loki. */
            LOG_SOURCE,

            /** The profile has no Loki. */
            NO_LOKI,
        }
    }

    public enum class Orientation { AUTO, HORIZONTAL, VERTICAL }

    /** Whether a single value has its name. The type AUTO shows the names of several values. */
    public enum class TextMode { AUTO, VALUE, VALUE_AND_NAME, NAME, NONE }
}
