package org.dr460nf1r3.dragoneye.core.assistant.model

import kotlinx.serialization.Serializable

@Serializable
public data class ToolResult(
    val callId: String,
    val content: String,
    val isError: Boolean = false,
)
