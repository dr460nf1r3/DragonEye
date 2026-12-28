package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** A regular expression of a panel that has no effect. It takes too long, or the app cannot read it. */
@Serializable
public data class RefusedRegex(
    val expression: String,
    val isSlow: Boolean,
)
