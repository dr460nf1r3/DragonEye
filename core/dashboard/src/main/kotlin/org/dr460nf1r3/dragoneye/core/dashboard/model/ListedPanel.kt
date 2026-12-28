package org.dr460nf1r3.dragoneye.core.dashboard.model

/** A panel before its first query. A surface gets no values of a panel with a [refusal]. */
public data class ListedPanel(
    val panel: Panel,
    val refusal: Refusal? = null,
) {
    public enum class Refusal {
        /** Its result can have a part of a log line or a span. */
        CONFIDENTIAL,

        /** The app does not have one of its transformations, so its values would be wrong. */
        TRANSFORMATION,
    }
}
