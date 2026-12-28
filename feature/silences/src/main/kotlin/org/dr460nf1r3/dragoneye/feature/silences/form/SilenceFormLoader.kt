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
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.userName
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import java.time.Clock
import javax.inject.Inject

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
        ): Outcome<SilenceFormStart?> =
            sessions.userName(profile.id).then { creator ->
                val silence = key.silence
                val fingerprint = key.fingerprint
                when {
                    silence != null -> edit(profile, SilenceId(silence), creator)
                    fingerprint != null -> silenceAlert(profile, Fingerprint(fingerprint), creator)
                    else -> Outcome.Success(SilenceFormStart(profile, empty(creator), before = null))
                }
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
                val copy = drafts.extend(this, SilencePeriod.ONE_HOUR.duration)
                SilenceFormStart(profile, copy.copy(creator = creator), before = null)
            } else {
                SilenceFormStart(profile, toDraft(), before = this)
            }

        private suspend fun silenceAlert(
            profile: Profile,
            fingerprint: Fingerprint,
            creator: String,
        ): Outcome<SilenceFormStart?> =
            source.alerts(profile).then { all ->
                val alerts = all.filter { it.fingerprint == fingerprint }
                val draft = drafts.silence(alerts = alerts, end = inOneHour(), creator = creator, comment = "")
                Outcome.Success(draft?.let { SilenceFormStart(profile, it, before = null) })
            }

        private fun empty(creator: String): SilenceDraft =
            SilenceDraft(
                matchers = listOf(LabelMatcher(name = "", value = "")),
                end = inOneHour(),
                creator = creator,
                comment = "",
            )

        private fun inOneHour() = clock.instant() + SilencePeriod.ONE_HOUR.duration
    }
