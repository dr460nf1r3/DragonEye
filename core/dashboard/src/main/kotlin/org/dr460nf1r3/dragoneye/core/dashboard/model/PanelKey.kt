package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** Unique in one view. A repeated panel has one ID in Grafana, so each copy needs its own key. */
@JvmInline
@Serializable
public value class PanelKey(
    public val value: String,
)
