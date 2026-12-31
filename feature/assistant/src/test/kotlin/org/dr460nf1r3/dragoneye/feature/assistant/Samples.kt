package org.dr460nf1r3.dragoneye.feature.assistant

import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection

internal const val SAMPLE_KEY = "example-key"

internal val CLOUD =
    ModelConnection(
        id = ConnectionId("cloud"),
        format = ApiFormat.ANTHROPIC,
        address = "https://api.anthropic.com",
        model = "claude-opus-5-6",
        key = ApiKey(SAMPLE_KEY),
    )

internal val LOCAL =
    ModelConnection(
        id = ConnectionId("local"),
        format = ApiFormat.OPENAI_CHAT,
        address = "https://models.home.example.org",
        model = "qwen3:14b",
    )
