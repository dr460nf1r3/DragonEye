package org.dr460nf1r3.dragoneye.feature.assistant.chat

import kotlinx.coroutines.CoroutineScope
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatEngine
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import javax.inject.Inject

/** What a [ChatSession] needs of the app. */
internal data class ChatParts
    @Inject
    constructor(
        val chats: ProfileChats,
        val network: DeviceNetwork,
        val threads: CalculationThreads,
        val engines: @JvmSuppressWildcards (CoroutineScope) -> ChatEngine,
    )
