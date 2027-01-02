package org.dr460nf1r3.dragoneye.core.assistant.investigation

import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatStore
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelClient
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/** What an investigation needs besides the tools. It has no profile, because it can run for each one. */
public data class InvestigationServices(
    val profiles: ProfileStore,
    val owners: ProfileOwners,
    val models: ModelClient,
    val settings: AssistantSettings,
    val chats: ChatStore,
    val threads: CalculationThreads = CalculationThreads(),
)
