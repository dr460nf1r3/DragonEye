package org.dr460nf1r3.dragoneye.feature.assistant.overview

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.InvestigationChoice
import org.dr460nf1r3.dragoneye.feature.assistant.ModelName

@Immutable
internal sealed interface AssistantState {
    data object Loading : AssistantState

    data object Off : AssistantState

    data class On(
        val profile: String,
        val model: ModelName,
        val access: Access = Access.READ_ONLY,
        val isPromptEdited: Boolean = false,
        val areChatsKept: Boolean = true,
        val investigation: InvestigationChoice = InvestigationChoice(),
        /** False if Android or the profile blocks them. There is no investigation without a notification. */
        val areNotificationsOn: Boolean = true,
        val notice: AssistantNotice? = null,
    ) : AssistantState
}
