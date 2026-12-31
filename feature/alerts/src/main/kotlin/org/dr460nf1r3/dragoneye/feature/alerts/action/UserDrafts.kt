package org.dr460nf1r3.dragoneye.feature.alerts.action

import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.core.alerts.SilenceTarget
import org.dr460nf1r3.dragoneye.core.alerts.problemsAt
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.userName
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

/** Makes the drafts for the actions of the user at the current time. A draft is null if the alerts share no label. */
internal class UserDrafts
    @Inject
    constructor(
        private val sessions: Sessions,
        private val drafts: SilenceDrafts,
        private val clock: Clock,
    ) {
        val now: Instant get() = clock.instant()

        suspend fun userOf(profile: Profile): Outcome<String> = sessions.userName(profile.id)

        fun draftOf(
            action: AlertAction.NewSilence,
            target: SilenceTarget,
            profile: Profile,
            user: String,
        ): SilenceDraft? =
            when (action) {
                is AlertAction.Acknowledge -> {
                    drafts.acknowledge(target, user, profile.silenceRules)
                }

                is AlertAction.SilenceAlerts -> {
                    drafts.silence(
                        target = target,
                        end = action.end.from(now),
                        creator = user,
                        comment = action.comment,
                    )
                }
            }

        fun draftOf(action: AlertAction.Extend): SilenceDraft = drafts.extend(action.silence, action.period.duration)

        /** Only to see what a silence for the [target] matches, before its end and its comment are known. */
        fun preview(target: SilenceTarget): SilenceDraft? =
            drafts.silence(target = target, end = now, creator = "", comment = "")

        fun isLate(draft: SilenceDraft): Boolean = SilenceProblem.ENDS_TOO_EARLY in draft.problemsAt(now)
    }
