package org.dr460nf1r3.dragoneye.feature.assistant.investigation

import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.notify.Investigation
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatScreenState

/** An alert group of the [profile]. Its [investigation] is null after its end. */
internal data class InvestigatedGroup(
    val profile: Profile,
    val investigation: Investigation?,
) {
    fun toPage(chat: ChatScreenState): InvestigationPage =
        if (investigation == null) {
            InvestigationPage.Over
        } else {
            InvestigationPage.Shown(profile = profile, investigation = investigation, chat = chat)
        }
}

/** What the next question sends. The model of the investigation knows the alert already. */
internal fun InvestigatedGroup.contextFor(chat: ChatId?): ScreenContext =
    if (investigation == null || investigation.isIn(chat)) {
        ScreenContext.Nothing
    } else {
        val judged = investigation.state as? InvestigationState.Judged
        ScreenContext.Investigated(investigation.alerts, judged?.verdict)
    }

/**
 * The state after this one. An end of the alerts removes the result of the investigation at once, but not from the
 * screen of a user who reads it.
 */
internal fun InvestigatedGroup?.next(group: InvestigatedGroup?): InvestigatedGroup? {
    if (this == null || group == null || profile.id != group.profile.id) return group
    val isRead = investigation?.hasEnded == true
    return if (isRead && group.investigation == null) this else group
}

/** The chat with the complete answer, if the phone keeps it. A chat that still runs belongs to its run. */
internal fun Investigation.answeredIn(kept: List<Chat>): Chat? =
    if (state is InvestigationState.Judged) kept.find { isIn(it.id) && it.turns.lastOrNull()?.end != null } else null

internal fun Investigation.isIn(chat: ChatId?): Boolean = chat != null && chat.value == this.chat

private val Investigation.hasEnded: Boolean
    get() = state is InvestigationState.Judged || state is InvestigationState.Failed
