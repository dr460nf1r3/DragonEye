package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** What an element of a canvas looks like. */
@Serializable
public sealed interface CanvasFigure {
    /** A [form] with a text on it. */
    @Serializable
    public data class Shape(
        val form: Form,
        val label: Label? = null,
    ) : CanvasFigure

    /** A text that says why it has no value. */
    @Serializable
    public data class Metric(
        val label: Label,
    ) : CanvasFigure

    /** The [path] is the one of a file of Grafana. */
    @Serializable
    public data class Icon(
        val path: Dimension.Text,
        val color: Dimension.Color,
    ) : CanvasFigure

    @Serializable
    public data class Server(
        val kind: Kind,
        val status: Dimension.Color,
        val bulb: Dimension.Color,
    ) : CanvasFigure {
        public enum class Kind { SINGLE, STACK, DATABASE, TERMINAL }
    }

    @Serializable
    public data class Button(
        val label: Label,
    ) : CanvasFigure

    /** An element that the app does not draw, with the [field] that it shows. */
    @Serializable
    public data class Other(
        val typeName: String,
        val field: String? = null,
    ) : CanvasFigure

    public enum class Form { RECTANGLE, ELLIPSE, TRIANGLE, CLOUD, PARALLELOGRAM }

    /** The [size] is in pixels of the browser. Null has the one of its page. */
    @Serializable
    public data class Label(
        val text: Dimension.Text = Dimension.Text(""),
        val color: Dimension.Color? = null,
        val size: Float? = null,
        val horizontal: Align = Align.CENTER,
        val vertical: Align = Align.CENTER,
    )

    public enum class Align { START, CENTER, END }
}
