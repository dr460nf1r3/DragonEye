package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.read.MATCHER_MEANING
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.freeText
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.writtenMatchersIn
import org.dr460nf1r3.dragoneye.core.model.Profile

private const val MINUTES_OF_A_YEAR = 525_600L

internal class SuggestSilence(
    private val services: ActionServices.Silences,
    private val actions: SuggestedActions,
    private val moments: Moments,
) : Tool<SuggestSilence.Input>(
        ToolName.SUGGEST_SILENCE,
        Input.serializer(),
        "Suggests a silence: CREATE needs matchers, minutes and a comment. CHANGE needs the ID and what is new. " +
            "EXTEND needs the ID and minutes. END needs the ID. It changes nothing until the user taps the button.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        input.comment?.let { freeText(name = "comment", text = it) }
        if (input.minutes != null && input.minutes !in 1..MINUTES_OF_A_YEAR) fail("The minutes are 1 to one year.")
        return PreparedCall(
            input.matchers
                .orEmpty()
                .joinToString()
                .ifEmpty { input.id.orEmpty() },
        ) {
            val action = actionOf(profile, input)
            val checked = if (action is SuggestedAction.SavesSilence) action.checked(moments) else action
            actions.suggest(profile, checked)
        }
    }

    private suspend fun actionOf(
        profile: Profile,
        input: Input,
    ): SuggestedAction =
        when (input.kind) {
            Kind.CREATE -> {
                val comment = input.comment ?: fail("CREATE needs a comment.")
                SuggestedAction.CreateSilence(
                    matchers = writtenMatchersIn(input.matchers.orEmpty()),
                    minutes = input.minutes ?: fail("CREATE needs minutes."),
                    comment = withOrigin(comment.ifBlank { fail("CREATE needs a comment.") }),
                )
            }

            Kind.CHANGE -> {
                val before = find(profile, input)
                SuggestedAction.ChangeSilence(
                    before = before,
                    matchers = input.matchers?.let(::writtenMatchersIn) ?: before.matchers,
                    minutes = input.minutes,
                    comment = withOrigin(input.comment ?: before.comment),
                )
            }

            Kind.EXTEND -> {
                val minutes = input.minutes ?: fail("EXTEND needs minutes.")
                SuggestedAction.ExtendSilence(find(profile, input), minutes)
            }

            Kind.END -> {
                SuggestedAction.EndSilence(find(profile, input))
            }
        }

    private suspend fun find(
        profile: Profile,
        input: Input,
    ): Silence =
        services.control
            .silences(profile)
            .orFail()
            .find { it.id.value == input.id && it.state != SilenceState.EXPIRED }
            ?: fail("There is no active silence with this ID. list_silences gives the IDs.")

    @Serializable
    enum class Kind { CREATE, CHANGE, EXTEND, END }

    @Serializable
    data class Input(
        val kind: Kind,
        @Meaning("The ID of the silence from list_silences. Not for CREATE.")
        val id: String? = null,
        @Meaning(MATCHER_MEANING)
        val matchers: List<String>? = null,
        @Meaning("How long the silence lasts from now, or how much longer for EXTEND.")
        val minutes: Long? = null,
        @Meaning("Why the alerts are silenced, in one short sentence for the other operators.")
        val comment: String? = null,
    )
}
