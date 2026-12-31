package org.dr460nf1r3.dragoneye.feature.assistant.setup

import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat

/**
 * The formats that the user can choose. The check finds out which request a server with the format of OpenAI has. The
 * [address] is the one of the provider itself.
 */
internal enum class FormFormat(
    val address: String,
    val request: ApiFormat,
) {
    ANTHROPIC("https://api.anthropic.com", ApiFormat.ANTHROPIC),
    OPENAI("https://api.openai.com", ApiFormat.OPENAI_RESPONSES),
}
