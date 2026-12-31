package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** How a table shows one column. See [FieldOptions] for null. */
@Serializable
public data class CellStyle(
    val look: Look? = null,
    val alignment: Alignment? = null,
    /** The width of the column in the pixels of a browser. */
    val width: Int? = null,
    val minWidth: Int? = null,
    val isHeaderHidden: Boolean? = null,
    val isWrapped: Boolean? = null,
    /** The user can choose some of the values. */
    val isFilterable: Boolean? = null,
    /** The calculations below the column. */
    val footer: List<Calculation>? = null,
) {
    public enum class Alignment { AUTO, LEFT, CENTER, RIGHT }

    @Serializable
    public sealed interface Look {
        @Serializable
        public data object Plain : Look

        @Serializable
        public data object ColoredText : Look

        /** The cell, or all cells of its row, have the color of the value behind their text. */
        @Serializable
        public data class ColoredBackground(
            val isGradient: Boolean = false,
            val isWholeRow: Boolean = false,
        ) : Look

        @Serializable
        public data class Gauge(
            val displayMode: PanelContent.BarGauge.DisplayMode,
            val valueMode: PanelContent.BarGauge.ValueMode,
        ) : Look

        /** Each value of the cell is in a colored pill. */
        @Serializable
        public data object Pill : Look

        /** The course of the series in the cell, with the number that stands for it. */
        @Serializable
        public data class Sparkline(
            val isValueHidden: Boolean = false,
        ) : Look

        /** The titles of the links in place of the value. */
        @Serializable
        public data object Links : Look
    }
}
