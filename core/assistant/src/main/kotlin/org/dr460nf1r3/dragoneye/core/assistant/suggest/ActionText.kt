package org.dr460nf1r3.dragoneye.core.assistant.suggest

import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine

/** The action in English for the model. It says what the app made of the input, so the model sees a difference. */
internal fun SuggestedAction.forModel(): String =
    when (this) {
        is SuggestedAction.SavesSilence -> silenceForModel()
        is SuggestedAction.EndSilence -> "end the silence ${before.id.value}"
        is SuggestedAction.CreateAnnotation -> newAnnotationForModel()
        is SuggestedAction.ChangeAnnotation -> "change the annotation $id to: ${shortLine(after.text)}"
        is SuggestedAction.DeleteAnnotation -> "delete the annotation $id: ${shortLine(before.text)}"
        is SuggestedAction.Star -> starForModel()
        is SuggestedAction.SaveQuery -> "save the query ${query.name}: ${shortLine(query.expression)}"
        is SuggestedAction.ChangeNotifications -> "change the notifications to ${after.forModel()}"
    }

private fun SuggestedAction.Star.starForModel(): String =
    "${if (isStarred) "star" else "remove the star of"} the dashboard ${shortLine(dashboard)}"

private fun SuggestedAction.CreateAnnotation.newAnnotationForModel(): String {
    val place =
        when (target) {
            is NamedTarget.Panel -> "the panel ${shortLine(target.panel)} of ${shortLine(target.dashboard)}"
            is NamedTarget.Dashboard -> "the dashboard ${shortLine(target.dashboard)}"
            NamedTarget.Organisation -> "all dashboards that show the tags ${shortLine(values.tags.joinToString())}"
        }
    return "annotate $place: ${shortLine(values.text)}"
}

private fun SuggestedAction.SavesSilence.silenceForModel(): String =
    when (this) {
        is SuggestedAction.Acknowledge -> "acknowledge ${alertNames()} for $minutes minutes, ${what()}"
        is SuggestedAction.CreateSilence -> "silence for $minutes minutes, ${what()}"
        is SuggestedAction.ChangeSilence -> "change the silence ${before.id.value}, ${what()}"
        is SuggestedAction.ExtendSilence -> "extend the silence ${before.id.value} by $minutes minutes"
    }

private fun SuggestedAction.Acknowledge.alertNames() = alerts.joinToString(transform = ::shortLine)

private fun SuggestedAction.SavesSilence.what() = "matchers ${matchers.joinToString()}, comment: ${shortLine(comment)}"

internal fun NotificationValues.forModel(): String =
    "receivers=${receivers.ifEmpty { "all" }} matchers=$matchers severities=$severities quietHours=${quietHours ?: "none"}"

/** Tells the other operators where the silence comes from, and stays one time in a changed one. */
internal fun withOrigin(comment: String): String =
    if (ORIGIN in comment) comment else "${comment.trim()} ($ORIGIN)".trim()

/** The app writes the end of a comment of a [SilenceDraft] in English, as the other actions do. */
internal const val ORIGIN = "suggested by the assistant of DragonEye"
