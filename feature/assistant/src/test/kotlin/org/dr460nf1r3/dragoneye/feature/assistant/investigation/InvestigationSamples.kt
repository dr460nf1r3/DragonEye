package org.dr460nf1r3.dragoneye.feature.assistant.investigation

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatTurn
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.notify.Investigation
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.Verdict
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ANSWER
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatScreenState
import org.dr460nf1r3.dragoneye.feature.assistant.chat.MODEL
import org.dr460nf1r3.dragoneye.feature.assistant.chat.NOW
import org.dr460nf1r3.dragoneye.feature.assistant.chat.STEPS
import org.dr460nf1r3.dragoneye.feature.assistant.chat.TURN
import org.dr460nf1r3.dragoneye.feature.assistant.chat.shown
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.groupOf
import java.time.Duration

internal const val CHAT = "investigation"
internal const val STEP_IN_REASON = "The disk of db1 is full since the backup of 11:20, and Postgres cannot write."

internal fun firing(
    name: String = "DiskFull",
    summary: String = "The disk of db1 is full",
): Alert =
    groupOf(name).alerts.single().copy(
        annotations = mapOf("summary" to summary),
        startedAt = NOW - Duration.ofMinutes(12),
    )

internal fun judged(
    advice: Verdict.Advice = Verdict.Advice.STEP_IN,
    reason: String? = STEP_IN_REASON,
): InvestigationState.Judged = InvestigationState.Judged(Verdict(advice, reason), at = NOW - Duration.ofMinutes(10))

internal fun investigation(
    state: InvestigationState = judged(),
    alerts: List<Alert> = listOf(firing()),
): Investigation = Investigation(alerts = alerts, queuedAt = NOW - Duration.ofMinutes(12), state = state, chat = CHAT)

internal val FIRST_ANSWER =
    ChatTurn(
        question = "DiskFull",
        context = ScreenContext.OneAlert(firing()),
        texts = listOf(ANSWER),
        steps = STEPS.take(3),
        end = TurnEnd.Completed,
    )

internal val FOLLOW_UP =
    TURN.copy(
        question = "Which backups can I delete?",
        context = ScreenContext.Nothing,
        texts = listOf("The dumps of **November** are already on the other server. They need 210 GB."),
        steps = STEPS.take(2),
    )

/** The chat of the investigation with these [turns]. */
internal fun answers(vararg turns: ChatTurn = arrayOf(FIRST_ANSWER)): ChatScreenState =
    ChatScreenState(model = MODEL, chat = ChatId(CHAT), turns = turns.map { it.shown() })

/** The chat before a question, if the phone does not have the one of the investigation. */
internal val NO_CHAT =
    ScreenContext.Investigated(listOf(firing())).let { ChatScreenState(model = MODEL, screen = it, context = it) }

internal fun shown(
    investigation: Investigation = investigation(),
    chat: ChatScreenState = answers(),
) = InvestigationPage.Shown(profile = SAMPLE_PROFILE, investigation = investigation, chat = chat)
