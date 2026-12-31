package org.dr460nf1r3.dragoneye.assistant

import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.PanelPlace
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.model.FormOrigin
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.core.ui.navigation.Prefill
import org.dr460nf1r3.dragoneye.feature.assistant.chat.SuggestionForm
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.AnnotationContent
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.FullScreenPanelKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import java.time.Duration

private const val SEPARATOR = '/'

/** Opens the usual form with the values of the [action]. An action without a form opens nothing. */
internal fun Navigator.openForm(
    form: SuggestionForm,
    action: SuggestedAction,
) {
    action.formKey(form.toOrigin())?.let(::open)
}

private fun SuggestedAction.formKey(origin: FormOrigin): NavKey? =
    when (this) {
        is SuggestedAction.SavesSilence -> {
            SilenceFormKey(silence = changedSilence(), prefill = Prefill(toValues(), origin))
        }

        is SuggestedAction.CreateAnnotation -> {
            place?.formKey(AnnotationContent(values), origin)
        }

        is SuggestedAction.ChangeAnnotation -> {
            place?.formKey(AnnotationContent(draft = after, id = id, before = before), origin)
        }

        is SuggestedAction.SaveQuery -> {
            ConsoleKey(query.toConsole(), Prefill(query.name, origin))
        }

        is SuggestedAction.EndSilence,
        is SuggestedAction.DeleteAnnotation,
        is SuggestedAction.Star,
        is SuggestedAction.ChangeNotifications,
        -> {
            null
        }
    }

private fun SuggestedAction.SavesSilence.changedSilence(): String? =
    when (this) {
        is SuggestedAction.Acknowledge, is SuggestedAction.CreateSilence -> null
        is SuggestedAction.ChangeSilence -> before.id.value
        is SuggestedAction.ExtendSilence -> before.id.value
    }

private fun SuggestedAction.SavesSilence.toValues(): SilenceFormKey.Values =
    when (this) {
        is SuggestedAction.Acknowledge -> {
            SilenceFormKey.Values(matchers = matchers, minutes = minutes, comment = comment)
        }

        is SuggestedAction.CreateSilence -> {
            SilenceFormKey.Values(matchers = matchers, minutes = minutes, comment = comment)
        }

        is SuggestedAction.ChangeSilence -> {
            SilenceFormKey.Values(matchers = matchers, minutes = minutes, comment = comment)
        }

        is SuggestedAction.ExtendSilence -> {
            SilenceFormKey.Values(end = before.end + Duration.ofMinutes(minutes))
        }
    }

private fun PanelPlace.formKey(
    content: AnnotationContent,
    origin: FormOrigin,
) = FullScreenPanelKey(uid = dashboardUid, panel = panel.value, prefill = Prefill(content, origin))

// A query of log lines has no mode. The console can save it too, although it does not draw the lines.
private fun QueryLog.Saved.toConsole() =
    ConsoleQuery(expression = expression, mode = mode ?: ConsoleQuery.Mode.TABLE, language = language)

private fun SuggestionForm.toOrigin() = FormOrigin("${suggestion.value}$SEPARATOR${chat.value}")

/** The suggestion whose form has this origin. */
internal fun FormOrigin.toForm(): SuggestionForm =
    SuggestionForm(
        chat = ChatId(value.substringAfter(SEPARATOR)),
        suggestion = SuggestionId(value.substringBefore(SEPARATOR).toInt()),
    )
