package org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.assistant.suggest.NamedTarget
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.feature.assistant.R

/** All values of the action. What the model wrote freely says so in its name. */
@Composable
@ReadOnlyComposable
internal fun SuggestedAction.values(): List<SuggestedValue> =
    when (this) {
        is SuggestedAction.Acknowledge -> alertNames() + newSilence(minutes)
        is SuggestedAction.CreateSilence -> newSilence(minutes)
        is SuggestedAction.ChangeSilence -> changedSilence()
        is SuggestedAction.ExtendSilence -> longerSilence()
        is SuggestedAction.EndSilence -> oldSilence(before)
        is SuggestedAction.CreateAnnotation -> target.names() + newAnnotation(values)
        is SuggestedAction.ChangeAnnotation -> changedAnnotation(before, after)
        is SuggestedAction.DeleteAnnotation -> oldAnnotation(before)
        is SuggestedAction.Star -> listOf(dashboard(dashboard))
        is SuggestedAction.SaveQuery -> savedQuery()
        is SuggestedAction.ChangeNotifications -> changedNotifications(before, after)
    }

@Composable
@ReadOnlyComposable
private fun SuggestedAction.Acknowledge.alertNames(): List<SuggestedValue> =
    listOf(
        SuggestedValue(
            name = stringResource(R.string.assistant_chat_alerts),
            text = alerts.joinToString("\n", transform = ::wholeName),
        ),
    )

@Composable
@ReadOnlyComposable
private fun NamedTarget.names(): List<SuggestedValue> =
    when (this) {
        is NamedTarget.Panel -> {
            listOf(dashboard(dashboard), panel(wholeName(panel)))
        }

        is NamedTarget.Dashboard -> {
            listOf(
                dashboard(dashboard),
                panel(stringResource(R.string.assistant_chat_value_all)),
            )
        }

        NamedTarget.Organisation -> {
            listOf(taggedDashboards())
        }
    }

@Composable
@ReadOnlyComposable
private fun panel(name: String) = value(R.string.assistant_chat_value_panel, name)

@Composable
@ReadOnlyComposable
private fun taggedDashboards() =
    value(R.string.assistant_chat_value_dashboard, stringResource(R.string.assistant_chat_value_tagged_dashboards))

@Composable
@ReadOnlyComposable
private fun dashboard(name: String) = value(R.string.assistant_chat_value_dashboard, wholeName(name))

@Composable
@ReadOnlyComposable
private fun SuggestedAction.SaveQuery.savedQuery(): List<SuggestedValue> {
    val old = before
    return listOfNotNull(
        value(R.string.assistant_chat_value_model_name, wholeName(query.name)),
        SuggestedValue(
            name = stringResource(R.string.assistant_chat_value_query),
            text = wholeQuery(query.expression),
            before = old?.expression?.takeIf { it != query.expression }?.let(::wholeQuery),
        ),
        value(R.string.assistant_chat_value_language, query.language.shownName),
        query.mode?.let { mode ->
            value(R.string.assistant_chat_value_view, stringResource(mode.title))
        },
    )
}

private val QueryLanguage.shownName: String
    get() =
        when (this) {
            QueryLanguage.PROMQL -> "PromQL"
            QueryLanguage.LOGQL -> "LogQL"
        }

@get:StringRes
private val ConsoleQuery.Mode.title: Int
    get() =
        when (this) {
            ConsoleQuery.Mode.TABLE -> R.string.assistant_chat_value_table
            ConsoleQuery.Mode.GRAPH -> R.string.assistant_chat_value_graph
        }
