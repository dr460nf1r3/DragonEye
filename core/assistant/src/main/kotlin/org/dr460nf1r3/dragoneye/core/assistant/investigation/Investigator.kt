package org.dr460nf1r3.dragoneye.core.assistant.investigation

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatCopies
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatProblem
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatRules
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatServices
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatState
import org.dr460nf1r3.dragoneye.core.assistant.engine.Conversation
import org.dr460nf1r3.dragoneye.core.assistant.engine.OpenChats
import org.dr460nf1r3.dragoneye.core.assistant.engine.answersOf
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.Toolbox
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ownerOf
import org.dr460nf1r3.dragoneye.core.model.serverLine
import org.dr460nf1r3.dragoneye.core.notify.Investigation
import org.dr460nf1r3.dragoneye.core.notify.InvestigationEnd
import org.dr460nf1r3.dragoneye.core.notify.InvestigationProblem
import org.dr460nf1r3.dragoneye.core.notify.InvestigationRun
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.ShownInvestigations
import org.dr460nf1r3.dragoneye.core.notify.Verdict
import java.util.Locale

/**
 * Asks the model about an alert group with the engine of the chat. Nobody watches it, so it never has the free queries.
 * It keeps the chat only at its end, so an attempt that stops leaves no half chat in the list.
 */
public class Investigator(
    private val services: InvestigationServices,
    private val toolbox: Toolbox,
    private val source: AlertSource,
    private val states: ShownInvestigations,
    private val moments: Moments,
    /** The language of the answer. Asks each time, because the user can change it. */
    private val language: () -> Locale,
) : InvestigationRun {
    override suspend fun investigate(
        profile: Profile,
        group: NotificationKey,
        isLastAttempt: Boolean,
    ): InvestigationEnd {
        val investigation = states.investigation(profile.id, group).first()
        val owner = services.owners.ownerOf(profile)
        return if (investigation == null || investigation.state.isResult || owner == null) {
            InvestigationEnd.Done
        } else {
            start(OpenInvestigation(profile, group, investigation), owner, isLastAttempt)
        }
    }

    private suspend fun start(
        work: OpenInvestigation,
        owner: String,
        isLastAttempt: Boolean,
    ): InvestigationEnd {
        val isWanted = isWanted(work)
        val alerts = if (isWanted) activeAlerts(work) else emptyList()
        if (alerts.isNotEmpty()) {
            return attempt(
                work = work,
                chats = chatServices(work, owner),
                alerts = alerts,
                isLastAttempt = isLastAttempt,
            )
        }
        if (isWanted) {
            states.remove(work.profile, work.group, work.investigation.queuedAt)
        } else if (work.investigation.state.isVisible) {
            work.set(InvestigationState.Waiting)
        }
        return InvestigationEnd.Done
    }

    private suspend fun isWanted(work: OpenInvestigation): Boolean {
        val choice = services.settings.choice(work.profile.id).first()
        val isInTime = work.investigation.queuedAt + AssistantLimits.INVESTIGATION_WAIT >= moments.now()
        return isInTime && choice.connection != null && choice.investigation.isOn
    }

    // Without an answer of Alertmanager, the alerts of the start count. Prometheus and the logs can still say more.
    private suspend fun activeAlerts(work: OpenInvestigation): List<Alert> {
        val known = work.investigation.alerts
        return when (val firing = source.alerts(work.profile)) {
            is Outcome.Success -> {
                val active = firing.value.filter { it.state == AlertState.ACTIVE }
                known.mapNotNull { alert -> active.find(alert::isSameAs) }
            }

            is Outcome.Failure -> {
                known
            }
        }
    }

    private fun chatServices(
        work: OpenInvestigation,
        owner: String,
    ) = ChatServices(
        own =
            InvestigatedProfile(
                started = work.profile,
                owner = owner,
                queuedAt = work.investigation.queuedAt,
                investigation = states.investigation(work.profile.id, work.group),
                profiles = services.profiles,
                owners = services.owners,
            ),
        models = services.models,
        settings = services.settings,
        chats = services.chats,
        open = OpenChats(),
        threads = services.threads,
    )

    // Each end that is no result takes the line away again, also the stop by Android.
    private suspend fun attempt(
        work: OpenInvestigation,
        chats: ChatServices,
        alerts: List<Alert>,
        isLastAttempt: Boolean,
    ): InvestigationEnd {
        var again: InvestigationEnd.Again? = null
        var hasResult = false
        try {
            work.set(InvestigationState.Running(moments.now()))
            val answer = services.threads.calculate { ask(chats, alerts) }
            val fault = answer.fault?.takeIf { answer.verdict == null }
            val isRepeated = fault != null && fault.isTemporary && !isLastAttempt
            if (isRepeated) again = InvestigationEnd.Again(fault.after)
            if (!isRepeated && !answer.isOwnerGone) {
                withContext(NonCancellable) {
                    finish(work = work, chats = chats, answer = answer, problem = fault?.problem)
                }
                hasResult = true
            }
        } finally {
            if (!hasResult) withContext(NonCancellable) { work.set(InvestigationState.Waiting) }
        }
        return again ?: InvestigationEnd.Done
    }

    private suspend fun ask(
        chats: ChatServices,
        alerts: List<Alert>,
    ): Answer {
        val conversation = Conversation()
        val answers =
            answersOf(
                services = chats,
                toolbox = toolbox,
                conversation = conversation,
                moments = moments,
                rules = RULES,
            )
        val first = alerts.first()
        val inTime =
            withTimeoutOrNull(Investigation.TIME_LIMIT.toMillis()) {
                answers.ask(
                    run = checkNotNull(conversation.begin()),
                    question = serverLine(first.name ?: first.fingerprint.value),
                    context = ScreenContext.Investigated(alerts),
                    order = { investigationOrder(language(), it.hasSuggestions) },
                )
            }
        conversation.stop()
        return Answer(conversation.state.value, isInTime = inTime != null)
    }

    // The chat of a failure is useful only if the model found something before it.
    private suspend fun finish(
        work: OpenInvestigation,
        chats: ChatServices,
        answer: Answer,
        problem: InvestigationProblem?,
    ) {
        val chat = answer.chat?.takeIf { problem == null || it.messages.size > 1 }
        if (chat != null) ChatCopies(chats).save { chat }
        val state =
            if (problem == null) {
                val verdict = answer.verdict ?: Verdict(Verdict.Advice.NOT_CLEAR)
                InvestigationState.Judged(verdict, at = moments.now())
            } else {
                InvestigationState.Failed(problem)
            }
        states.change(work.profile, work.group, work.investigation.queuedAt) {
            it.copy(state = state, chat = chat?.run { id.value })
        }
    }

    private suspend fun OpenInvestigation.set(state: InvestigationState) =
        states.change(profile, group, investigation.queuedAt) { it.copy(state = state) }

    private data class OpenInvestigation(
        val profile: Profile,
        val group: NotificationKey,
        val investigation: Investigation,
    )

    private class Answer(
        state: ChatState,
        isInTime: Boolean,
    ) {
        val isOwnerGone: Boolean = state.problem == ChatProblem.NO_PROFILE
        val chat: Chat? = state.chat
        private val turn = state.chat?.run { turns.last() }

        /** The first thing that the model decided, also if the text after it is not complete. */
        val verdict: Verdict? = turn?.verdict
        val fault: InvestigationFault? =
            when {
                !isInTime -> InvestigationFault(InvestigationProblem.TOOK_TOO_LONG)
                state.problem != null -> InvestigationFault(InvestigationProblem.TURNED_OFF)
                else -> turn?.end.fault()
            }
    }

    private companion object {
        val RULES =
            ChatRules(
                rounds = AssistantLimits.INVESTIGATION_ROUNDS,
                mostAccess = Access.SUGGEST_CHANGES,
                extraTools = listOf(ToolName.GIVE_VERDICT),
            )
    }
}
