package org.dr460nf1r3.dragoneye.core.assistant.tool

import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction
import org.dr460nf1r3.dragoneye.core.notify.Verdict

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

    /** Counts only while an investigation runs, and only the first one. */
    data class Judged(
        val verdict: Verdict,
    ) : ToolAnswer
}
