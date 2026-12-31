package org.dr460nf1r3.dragoneye.core.assistant.suggest

import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.core.alerts.problemsAt
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolAnswer
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.model.Profile

// A name that is not blank, because only the confirmation needs the real one.
private const val ANY_CREATOR = "user"

/** The suggestion with the number of alerts that the app counted. It writes nothing. */
internal suspend fun SuggestedActions.suggest(
    profile: Profile,
    action: SuggestedAction,
): ToolAnswer = ToolAnswer.Suggested(action, count(profile, action).orFail())

/**
 * The same action, or a failure if the server would refuse its silence or if the silence would match everything. A
 * silence that already runs keeps its start in the past.
 */
internal fun <T : SuggestedAction.SavesSilence> T.checked(moments: Moments): T {
    val now = moments.now()
    val draft = toDraft(ANY_CREATOR, now)
    val problem = draft.problemsAt(now, knownStart = draft.start).firstOrNull() ?: return this
    fail(
        when (problem) {
            SilenceProblem.MATCHES_EVERYTHING -> "The matchers would match each alert. Add one with a fixed value."
            SilenceProblem.INVALID_MATCHER -> "A matcher is not valid."
            SilenceProblem.ENDS_TOO_EARLY -> "The silence would end in the past or before its start."
            SilenceProblem.STARTS_TOO_EARLY -> "The silence would start in the past."
            SilenceProblem.NO_COMMENT, SilenceProblem.NO_CREATOR -> "The silence needs a comment."
        },
    )
}
