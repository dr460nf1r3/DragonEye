package org.dr460nf1r3.dragoneye.core.assistant.model

import kotlinx.serialization.Serializable

@Serializable
public data class TokenUsage(
    val input: Long,
    val output: Long,
)
