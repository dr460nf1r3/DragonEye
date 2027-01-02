package org.dr460nf1r3.dragoneye.core.assistant.engine

import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName

/** What an answer can do. The default is for a question of the user. */
internal data class ChatRules(
    /** After this many rounds of tools, the answer stops. */
    val rounds: Int = AssistantLimits.TOOL_ROUNDS,
    /** A new chat has the access of the profile, but not more than this one. */
    val mostAccess: Access = Access.FREE_QUERIES,
    /** The tools of a new chat that no access has. */
    val extraTools: List<ToolName> = emptyList(),
)
