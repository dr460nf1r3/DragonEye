package org.dr460nf1r3.dragoneye.feature.assistant.investigation

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.notify.Investigation
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatScreenState

/** What the screen of an investigation shows. */
@Immutable
internal sealed interface InvestigationPage {
    data object Loading : InvestigationPage

    /** The alerts ended, and their investigation went with them. */
    data object Over : InvestigationPage

    data class Shown(
        val profile: Profile,
        val investigation: Investigation,
        val chat: ChatScreenState = ChatScreenState(),
    ) : InvestigationPage {
        /** True while the chat is the one of the investigation, whose first answer has no question of the user. */
        val hasAnswer: Boolean = investigation.isIn(chat.chat)

        /** How many turns at the start of the chat are not from the user. */
        val unasked: Int = if (hasAnswer) 1 else 0

        /** True after a question of the user. */
        val hasFollowUp: Boolean = chat.turns.size > unasked
    }
}
