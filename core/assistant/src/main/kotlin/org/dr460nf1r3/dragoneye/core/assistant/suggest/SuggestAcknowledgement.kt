package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.alerts.SilenceTarget
import org.dr460nf1r3.dragoneye.core.alerts.matches
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolAnswer
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.freeText
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.model.Profile

private const val MOST_NAMED = 5

internal class SuggestAcknowledgement(
    private val services: ActionServices.Silences,
    private val actions: SuggestedActions,
    private val drafts: SilenceDrafts,
    private val moments: Moments,
) : Tool<SuggestAcknowledgement.Input>(
        ToolName.SUGGEST_ACKNOWLEDGEMENT,
        Input.serializer(),
        "Suggests to acknowledge one alert, or a group whose common labels match no other alert. This silences them " +
            "for the short time that the user chose. It changes nothing until the user taps the button.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        freeText(name = "reason", text = input.reason)
        return PreparedCall(input.fingerprints.joinToString()) { suggestion(profile, input) }
    }

    private suspend fun suggestion(
        profile: Profile,
        input: Input,
    ): ToolAnswer {
        val wanted = input.fingerprints.map(::Fingerprint).toSet()
        val firing = services.source.alerts(profile).orFail()
        val alerts = firing.filter { it.fingerprint in wanted }
        val missing = wanted - alerts.map { it.fingerprint }.toSet()
        if (wanted.isEmpty() || missing.isNotEmpty()) fail("No alert fires with ${missing.joinToString { it.value }}.")
        val rules = profile.silenceRules
        val target = SilenceTarget(alerts, firing)
        val draft =
            drafts
                .acknowledge(target = target, creator = "", rules = rules, note = withOrigin(input.reason))
                ?: fail("The alerts have no label in common. Suggest one acknowledgement for each group.")
        draft.checkOthers(alerts, firing)
        val action =
            SuggestedAction.Acknowledge(
                alerts = alerts.map { it.name.orEmpty() }.distinct(),
                matchers = draft.matchers,
                minutes = rules.acknowledgementMinutes.toLong(),
                comment = draft.comment,
            )
        return actions.suggest(profile, action.checked(moments))
    }

    private fun SilenceDraft.checkOthers(
        chosen: List<Alert>,
        firing: List<Alert>,
    ) {
        val others = firing.filter { it !in chosen && matches(it) }.map { it.fingerprint.value }
        if (others.isEmpty()) return
        fail(
            "The common labels also match alerts that are not chosen (${others.size}), for example " +
                "${others.take(MOST_NAMED).joinToString()}. Add them, or suggest one acknowledgement for each alert.",
        )
    }

    @Serializable
    data class Input(
        @Meaning("The fingerprints of the alerts from list_alerts.")
        val fingerprints: List<String>,
        @Meaning("Why the alerts are acknowledged, in one short sentence for the other operators.")
        val reason: String,
    )
}
