package org.dr460nf1r3.dragoneye.core.assistant.tool

import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction

/** What a tool found. */
internal sealed interface ToolAnswer {
    data class Read(
        /** Plain text without a limit. The caller cuts it and marks it as data. */
        val text: String,
        val size: ResultSize,
    ) : ToolAnswer

    /** Nothing is written. The user sees the [action] and decides. */
    data class Suggested(
        val action: SuggestedAction,
        /** Null for an action without a silence. */
        val alerts: Int? = null,
    ) : ToolAnswer
}
