package org.dr460nf1r3.dragoneye.core.assistant.investigation

import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.notify.InvestigationProblem
import java.time.Duration

private val SERVER_ERRORS = 500..599

/** Why an attempt has no verdict. */
internal data class InvestigationFault(
    val problem: InvestigationProblem,
    /** True if another attempt can have a result. */
    val isTemporary: Boolean = false,
    /** What the server asked for. */
    val after: Duration? = null,
)

/** Null if the answer is complete. */
internal fun TurnEnd?.fault(): InvestigationFault? =
    when (this) {
        TurnEnd.Completed -> null
        TurnEnd.LimitReached -> InvestigationFault(InvestigationProblem.TOOK_TOO_LONG)
        TurnEnd.Stopped, TurnEnd.Incomplete, null -> InvestigationFault(InvestigationProblem.SERVER_FAILED)
        is TurnEnd.Failed -> failure.fault()
    }

internal fun ModelFailure.fault(): InvestigationFault =
    when (this) {
        ModelFailure.Unreachable, ModelFailure.Interrupted -> {
            InvestigationFault(InvestigationProblem.UNREACHABLE, isTemporary = true)
        }

        is ModelFailure.Server -> {
            InvestigationFault(InvestigationProblem.SERVER_FAILED, isTemporary = status in SERVER_ERRORS)
        }

        is ModelFailure.LimitReached -> {
            val pause = retryAfterSeconds?.let(Duration::ofSeconds)
            InvestigationFault(
                problem = InvestigationProblem.LIMIT_REACHED,
                isTemporary = pause == null || pause <= AssistantLimits.LONGEST_PAUSE,
                after = pause,
            )
        }

        ModelFailure.KeyRefused -> {
            InvestigationFault(InvestigationProblem.KEY_REFUSED)
        }

        is ModelFailure.Refused -> {
            InvestigationFault(InvestigationProblem.REFUSED)
        }

        is ModelFailure.NotFound,
        ModelFailure.ConversationTooLong,
        ModelFailure.UntrustedCertificate,
        ModelFailure.Redirected,
        ModelFailure.NoTools,
        ModelFailure.Unreadable,
        -> {
            InvestigationFault(InvestigationProblem.SERVER_FAILED)
        }
    }
