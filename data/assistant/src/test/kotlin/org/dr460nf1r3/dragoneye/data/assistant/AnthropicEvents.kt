package org.dr460nf1r3.dragoneye.data.assistant

internal const val STOP = """{"type":"message_stop"}"""

internal fun started(
    index: Int,
    block: String,
) = """{"type":"content_block_start","index":$index,"content_block":$block}"""

internal fun added(
    index: Int,
    delta: String,
) = """{"type":"content_block_delta","index":$index,"delta":$delta}"""

internal fun reason(
    name: String,
    more: String = "",
) = """{"type":"message_delta","delta":{"stop_reason":"$name"$more},"usage":{"output_tokens":42}}"""
