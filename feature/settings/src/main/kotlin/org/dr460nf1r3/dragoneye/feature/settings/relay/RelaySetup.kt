package org.dr460nf1r3.dragoneye.feature.settings.relay

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.alerts.AlertHistory
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccount
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccountSource
import org.dr460nf1r3.dragoneye.core.auth.RelayTokens
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Instant
import javax.inject.Inject

/** Saves the token of a relay and proves with it that the relay answers. */
class RelaySetup
    @Inject
    constructor(
        private val tokens: RelayTokens,
        private val accounts: RelayAccountSource,
        private val history: AlertHistory,
    ) {
        suspend fun hasToken(profile: Profile): Boolean = tokens.isSaved(profile).first()

        /** Null if the relay is older than its users, or if it does not answer. */
        suspend fun accountOf(profile: Profile): RelayAccount? = (accounts.account(profile) as? Outcome.Success)?.value

        /**
         * Call it after the [profile] is stored. The [pasted] token is null if the user keeps the saved one, and
         * [isRetry] is true if the call before this one had a problem. Null means that the relay works, that nothing
         * changed or that the profile has no relay.
         */
        suspend fun connect(
            profile: Profile,
            earlier: Profile?,
            pasted: String?,
            isRetry: Boolean,
        ): RelayProblem? {
            val isUnproven = isRetry || earlier?.relayUrl != profile.relayUrl || pasted != null
            val problem = changeToken(profile, pasted, isOldOneUseless = isUnproven && !hasToken(profile))
            return when {
                problem != null -> problem
                profile.relayUrl == null -> null
                !hasToken(profile) -> RelayProblem.MissingToken
                isUnproven -> askWithToken(profile)
                else -> null
            }
        }

        private suspend fun changeToken(
            profile: Profile,
            pasted: String?,
            isOldOneUseless: Boolean,
        ): RelayProblem? =
            when {
                profile.relayUrl != null && pasted != null -> {
                    (tokens.save(profile, pasted) as? Outcome.Failure)?.let { failure ->
                        if (failure.error is StackError.Malformed) {
                            RelayProblem.NotAToken
                        } else {
                            RelayProblem.TokenNotSaved(failure.error)
                        }
                    }
                }

                isOldOneUseless -> {
                    (tokens.delete(profile.id) as? Outcome.Failure)?.let { RelayProblem.TokenNotDeleted(it.error) }
                }

                else -> {
                    null
                }
            }

        // The health of the relay needs no token. A relay that is older than its users only has the history to ask.
        private suspend fun askWithToken(profile: Profile): RelayProblem? {
            val account = accounts.account(profile)
            val isOlder = account == Outcome.Failure(StackError.NotFound)
            return when (val answer = if (isOlder) history.find(profile, NOTHING) else account) {
                is Outcome.Success -> null
                is Outcome.Failure -> refusalOrFailure(profile, answer.error)
            }
        }

        private suspend fun refusalOrFailure(
            profile: Profile,
            error: StackError,
        ): RelayProblem =
            if (error is StackError.Forbidden) {
                tokens.delete(profile.id)
                RelayProblem.RefusedToken
            } else {
                RelayProblem.Failed(error)
            }

        private companion object {
            /** Alertmanager did not exist at this time, so the answer has no alert. */
            val NOTHING = HistoryQuery(TimeRange(start = Instant.EPOCH, end = Instant.EPOCH.plusSeconds(1)), limit = 1)
        }
    }
