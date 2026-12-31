package org.dr460nf1r3.dragoneye.core.assistant.connection

import kotlinx.serialization.Serializable

@Serializable
public enum class KeyHeader {
    /** `x-api-key` for Anthropic and `Authorization` for OpenAI. */
    OF_FORMAT,

    /** `Authorization: Bearer`, which some gateways need for each format. */
    BEARER,
}
