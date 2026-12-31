package org.dr460nf1r3.dragoneye.core.assistant.engine

import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatStore
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelClient
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.model.OwnProfile

/** What the engine needs besides the tools. */
public data class ChatServices(
    val own: OwnProfile,
    val models: ModelClient,
    val settings: AssistantSettings,
    val chats: ChatStore,
    val open: OpenChats,
    /** A result can have megabytes, which must not stop the main thread. */
    val threads: CalculationThreads = CalculationThreads(),
)
