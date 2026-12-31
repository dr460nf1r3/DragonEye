package org.dr460nf1r3.dragoneye.feature.silences.form

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.alerts.SilenceTarget
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.alerts.template.toDraft
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.userName
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.feature.silences.component.minutes
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import java.time.Clock
import java.time.Duration
import javax.inject.Inject

private val FIRST_PERIOD = SilencePeriod.ONE_HOUR

/** Reads what the form needs before the user can edit it. */
internal class SilenceFormLoader
    @Inject
    constructor(
        private val sessions: Sessions,
        private val source: AlertSource,
        private val silences: SilenceControl,
        private val drafts: SilenceDrafts,
        private val clock: Clock,
    ) {
        fun session(profile: Profile): Flow<SessionState> = sessions.state(profile.id)

        suspend fun alerts(profile: Profile): Outcome<List<Alert>> = source.alerts(profile)

        /** Null if the alert or the silence of the [key] does not exist any more. */
        suspend fun start(
            profile: Profile,
            key: SilenceFormKey,
        ): Outcome<SilenceFormStart?> {
            val start =
                sessions.userName(profile.id).then { creator ->
                    val silence = key.silence
                    val fingerprint = key.fingerprint
                    val template = key.template
                    when {
                        silence != null -> edit(profile, SilenceId(silence), creator)
                        fingerprint != null -> silenceAlert(profile, Fingerprint(fingerprint), creator)
                        template != null -> Outcome.Success(template.toStart(profile, creator))
                        else -> Outcome.Success(newSilence(profile, empty(creator)))
                    }
                }
            return start.then { Outcome.Success(it?.filledWith(key.prefill?.values ?: SilenceFormKey.Values())) }
        }

        // The form counts a duration from the start, so the values for a silence that starts later get a fixed end.
        private fun SilenceFormStart.filledWith(values: SilenceFormKey.Values): SilenceFormStart {
            val end = values.minutes?.let { clock.instant() + Duration.ofMinutes(it) } ?: values.end
            val isImmediate = hasStarted || draft.start == null
            return copy(
                draft =
                    draft.copy(
                        matchers = values.matchers ?: draft.matchers,
                        end = end ?: draft.end,
                        comment = values.comment ?: draft.comment,
                    ),
                minutes = if (end == null) minutes else values.minutes.takeIf { isImmediate }?.toInt(),
            )
        }

        private suspend fun edit(
            profile: Profile,
            id: SilenceId,
            creator: String,
        ): Outcome<SilenceFormStart?> =
            silences.silences(profile).then { all ->
                Outcome.Success(all.find { it.id == id }?.toStart(profile, creator))
            }

        // Alertmanager cannot start an expired silence again, so the user who makes the copy is its creator.
        private fun Silence.toStart(
            profile: Profile,
            creator: String,
        ): SilenceFormStart =
            if (state == SilenceState.EXPIRED) {
                val copy = drafts.extend(this, FIRST_PERIOD.duration)
                newSilence(profile, copy.copy(creator = creator))
            } else {
                SilenceFormStart(profile = profile, draft = toDraft(), before = this, minutes = null)
            }

        private suspend fun silenceAlert(
            profile: Profile,
            fingerprint: Fingerprint,
            creator: String,
        ): Outcome<SilenceFormStart?> =
            source.alerts(profile).then { all ->
                val alerts = all.filter { it.fingerprint == fingerprint }
                val target = SilenceTarget(alerts, firing = all)
                val draft = drafts.silence(target = target, end = firstEnd(), creator = creator, comment = "")
                Outcome.Success(draft?.let { newSilence(profile, it) })
            }

        private fun SilenceTemplate.toStart(
            profile: Profile,
            creator: String,
        ) = newSilence(profile, toDraft(clock.instant(), creator), minutes)

        private fun empty(creator: String): SilenceDraft =
            SilenceDraft(
                matchers = listOf(LabelMatcher(name = "", value = "")),
                end = firstEnd(),
                creator = creator,
                comment = "",
            )

        private fun newSilence(
            profile: Profile,
            draft: SilenceDraft,
            minutes: Int = FIRST_PERIOD.minutes,
        ) = SilenceFormStart(profile = profile, draft = draft, before = null, minutes = minutes)

        private fun firstEnd() = clock.instant() + FIRST_PERIOD.duration
    }
