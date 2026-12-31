package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.Serializable

/** Who opened a form with its own values. The form gives it to [PrefilledWrites] and does not know what it means. */
@JvmInline
@Serializable
public value class FormOrigin(
    public val value: String,
)
