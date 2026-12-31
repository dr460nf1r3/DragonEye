package org.dr460nf1r3.dragoneye.core.assistant.connection

import kotlinx.serialization.Serializable

@Serializable
public enum class ApiFormat {
    /** The request is `/v1/messages`. */
    ANTHROPIC,

    /** The request is `/v1/responses`. */
    OPENAI_RESPONSES,

    /** The request is `/v1/chat/completions`, for a compatible server that has no `/v1/responses`. */
    OPENAI_CHAT,
}
