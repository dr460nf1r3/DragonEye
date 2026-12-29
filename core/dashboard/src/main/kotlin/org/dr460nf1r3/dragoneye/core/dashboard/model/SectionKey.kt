package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** Unique in one dashboard. Each copy of a repeated row or tab has its own key, which stays when the values change. */
@JvmInline
@Serializable
public value class SectionKey(
    public val value: String,
)
