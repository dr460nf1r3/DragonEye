package org.dr460nf1r3.dragoneye.core.assistant.chat

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName

/** One call of a tool, as the list of the sources shows it. */
@Serializable
public data class ToolStep(
    /** The place in the turn. The ID of the call is no key, because some servers use one again. */
    val id: Int,
    /** Null if the model asked for a tool that the chat does not have. */
    val tool: ToolName?,
    /** The checked query or the search in one text. Empty if the tool needs none, or if the input was not valid. */
    val query: String = "",
    /** The screen with the same content. */
    val target: StepTarget? = null,
    val state: StepState = StepState.Running,
    /** The name of the data source of a free query. The [query] is then never cut, because it can write. */
    val source: String? = null,
)
