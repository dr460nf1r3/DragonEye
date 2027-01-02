package org.dr460nf1r3.dragoneye.core.assistant.investigation

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolAnswer
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.limited
import org.dr460nf1r3.dragoneye.core.model.serverText
import org.dr460nf1r3.dragoneye.core.notify.Verdict

private const val READ_FACTOR = 5
private val SPACES = Regex("""[ \t\r\n]+""")

/** The app reads the verdict only from here and never from a text. */
internal class GiveVerdict :
    Tool<GiveVerdict.Input>(
        ToolName.GIVE_VERDICT,
        Input.serializer(),
        "Gives the result of the investigation. The user sees it in the notification of the alert. Call it one time, " +
            "after you read the data. It changes nothing in the stack.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        val reason = reasonLine(input.reason)
        if (reason.isEmpty()) fail("The reason has no visible text. Write one sentence.")
        return PreparedCall { ToolAnswer.Judged(Verdict(input.verdict, reason)) }
    }

    @Serializable
    data class Input(
        @Meaning("What the operator should do.")
        val verdict: Verdict.Advice,
        @Meaning(
            "One sentence with the reason, which names the cause or what is missing. It is plain text with at most " +
                "${Verdict.REASON_CHARACTERS} characters.",
        )
        val reason: String,
    )
}

// In a notification, nothing of the model can look like a text of the app.
private fun reasonLine(text: String): String {
    val visible = serverText(text, limit = READ_FACTOR * Verdict.REASON_CHARACTERS)
    return limited(visible.replace(SPACES, " ").trim(), Verdict.REASON_CHARACTERS)
}
