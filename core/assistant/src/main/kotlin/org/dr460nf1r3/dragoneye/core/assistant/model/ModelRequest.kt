package org.dr460nf1r3.dragoneye.core.assistant.model

import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection

public data class ModelRequest(
    val connection: ModelConnection,
    val prompt: String,
    val tools: List<ToolDescription>,
    val messages: List<ModelMessage>,
)
