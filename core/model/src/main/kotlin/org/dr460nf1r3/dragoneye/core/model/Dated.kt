package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
public data class Dated<out T>(
    val value: T,
    @Serializable(InstantSerializer::class) val readAt: Instant,
)
