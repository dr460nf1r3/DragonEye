package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.model.then

/**
 * The way to save each silence. It asks before a silence hides more alerts than the operator possibly expects.
 * Without a [guard] no confirmation counts, so it never saves such a silence.
 */
public class RemoteControl(
    private val source: AlertSource,
    private val silences: SilenceControl,
    private val guard: ConfirmationGuard? = null,
) {
    /** A silence of more alerts than the [profile] permits needs a confirmation that the [guard] accepts. */
    public suspend fun submit(
        profile: Profile,
        draft: SilenceDraft,
        isConfirmed: Boolean,
    ): Outcome<Submission> =
        source.alerts(profile).then { alerts ->
            val matched = alerts.count(draft::matches)
            when {
                matched <= profile.silenceRules.confirmationLimit -> save(profile, draft)
                isConfirmed -> saveIfAccepted(profile, draft, matched)
                else -> Outcome.Success(Submission.NeedsConfirmation(matched))
            }
        }

    /**
     * Saves each of the [orders] by itself. The alerts of all drafts of a profile count together for its limit, and one
     * confirmation is for all profiles. If the alerts of a profile cannot be read, only its orders fail.
     */
    public suspend fun submitAll(
        orders: List<SilenceOrder>,
        isConfirmed: Boolean,
    ): BatchSubmission {
        val counts = count(orders)
        val matched = counts.sumOf { (it.matched as? Outcome.Success)?.value ?: 0 }
        val isTooMuch = counts.any(Count::isTooMuch)
        val refusal = if (isTooMuch && isConfirmed) confirm() as? UnlockResult.Refused else null
        return if (refusal == null && (isConfirmed || !isTooMuch)) {
            BatchSubmission.Ended(saveCounted(counts))
        } else {
            BatchSubmission.Waiting(Submission.NeedsConfirmation(matched, refusal))
        }
    }

    private suspend fun count(orders: List<SilenceOrder>): List<Count> =
        coroutineScope {
            orders
                .groupBy(SilenceOrder::profile)
                .map { (profile, own) -> async { Count(profile, own, countMatches(profile, own)) } }
                .awaitAll()
        }

    private suspend fun countMatches(
        profile: Profile,
        orders: List<SilenceOrder>,
    ): Outcome<Int> =
        source.alerts(profile).then { alerts ->
            Outcome.Success(alerts.count { alert -> orders.any { it.draft.matches(alert) } })
        }

    private suspend fun saveCounted(counts: List<Count>): Map<SilenceOrder, Outcome<SilenceId>> {
        val (known, unknown) = counts.partition { it.matched is Outcome.Success }
        val failed =
            unknown.flatMap { count ->
                count.orders.mapNotNull { order -> (count.matched as? Outcome.Failure)?.let { order to it } }
            }
        return silences.saveAll(known.flatMap(Count::orders)) + failed
    }

    private suspend fun confirm(): UnlockResult = guard?.check() ?: UnlockResult.NoPrompt

    private suspend fun saveIfAccepted(
        profile: Profile,
        draft: SilenceDraft,
        matched: Int,
    ): Outcome<Submission> =
        when (val answer = confirm()) {
            UnlockResult.Unlocked -> save(profile, draft)
            is UnlockResult.Refused -> Outcome.Success(Submission.NeedsConfirmation(matched, answer))
        }

    private suspend fun save(
        profile: Profile,
        draft: SilenceDraft,
    ): Outcome<Submission> = silences.save(profile, draft).then { Outcome.Success(Submission.Saved(it)) }

    private class Count(
        val profile: Profile,
        val orders: List<SilenceOrder>,
        val matched: Outcome<Int>,
    ) {
        val isTooMuch: Boolean
            get() = matched is Outcome.Success && matched.value > profile.silenceRules.confirmationLimit
    }
}
