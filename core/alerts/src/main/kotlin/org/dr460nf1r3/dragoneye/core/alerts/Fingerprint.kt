package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.serialization.Serializable

/** Alertmanager calculates it from the labels, so each occurrence of the same alert has the same one. */
@JvmInline
@Serializable
public value class Fingerprint(
    public val value: String,
)
