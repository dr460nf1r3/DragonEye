package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolAnswer
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.model.Profile

internal class SuggestAcknowledgement(
    private val services: ActionServices.Silences,
    private val actions: SuggestedActions,
    private val drafts: SilenceDrafts,
    private val moments: Moments,
) : Tool<SuggestAcknowledgement.Input>(
        ToolName.SUGGEST_ACKNOWLEDGEMENT,
        Input.serializer(),
        "Suggests to acknowledge alerts, which silences them for the short time that the user chose. It changes " +
            "nothing until the user taps the button.",
    ) {
    override fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall = PreparedCall(input.fingerprints.joinToString()) { suggestion(profile, input) }

    private suspend fun suggestion(
        profile: Profile,
        input: Input,
    ): ToolAnswer {
        val wanted = input.fingerprints.map(::Fingerprint).toSet()
        val alerts =
            services.source
                .alerts(profile)
                .orFail()
                .filter { it.fingerprint in wanted }
        val missing = wanted - alerts.map { it.fingerprint }.toSet()
        if (wanted.isEmpty() || missing.isNotEmpty()) fail("No alert fires with ${missing.joinToString { it.value }}.")
        val rules = profile.silenceRules
        val draft =
            drafts.acknowledge(alerts = alerts, creator = "", rules = rules, note = withOrigin(input.reason))
                ?: fail("The alerts have no label in common. Suggest one acknowledgement for each group.")
        val action =
            SuggestedAction.Acknowledge(
                alerts = alerts.map { shortLine(it.name.orEmpty()) }.distinct(),
                matchers = draft.matchers,
                minutes = rules.acknowledgementMinutes.toLong(),
                comment = draft.comment,
            )
        return actions.suggest(profile, action.checked(moments))
    }

    @Serializable
    data class Input(
        @Meaning("The fingerprints of the alerts from list_alerts.")
        val fingerprints: List<String>,
        @Meaning("Why the alerts are acknowledged, in one short sentence for the other operators.")
        val reason: String,
    )
}
