package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** How a gauge draws its value. The defaults are the ones of Grafana. */
@Serializable
public data class GaugeBar(
    /** A part of a third of the radius. */
    val widthFactor: Double = 0.5,
    val isRounded: Boolean = false,
    /** One segment is a bar without gaps. */
    val segments: Int = 1,
    /** From 0 to 1, where 1 is the widest gap that Grafana has. */
    val segmentSpacing: Double = 0.3,
    val endpoint: Endpoint = Endpoint.POINT,
    val hasGradient: Boolean = true,
) {
    /** The mark on the end of the bar. */
    public enum class Endpoint { POINT, GLOW, NONE }
}
