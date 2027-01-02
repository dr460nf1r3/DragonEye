package org.dr460nf1r3.dragoneye.feature.assistant.chat.source

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.chat.ToolStep
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.model.visibleQuery
import org.dr460nf1r3.dragoneye.core.model.visibleStart
import org.dr460nf1r3.dragoneye.feature.assistant.R

/** The request in one line, for example while it runs. */
@Composable
@ReadOnlyComposable
internal fun ToolStep.line(): String {
    val name = stringResource(tool.title)
    return if (query.isBlank()) name else stringResource(R.string.assistant_two_parts, name, visibleQuery(query))
}

@Composable
@ReadOnlyComposable
internal fun StepState.text(): String =
    when (this) {
        StepState.Running -> stringResource(R.string.assistant_chat_step_running)
        is StepState.Loaded -> size.text()
        is StepState.Suggested -> stringResource(R.string.assistant_chat_tool_suggestion)
        is StepState.Failed -> stringResource(R.string.assistant_chat_step_failed, visibleStart(message))
        StepState.Stopped -> stringResource(R.string.assistant_chat_stopped)
    }

@Composable
@ReadOnlyComposable
private fun ResultSize.text(): String {
    val text = pluralStringResource(id = unit.words, count = count, count)
    return if (isPartial) stringResource(R.string.assistant_chat_step_partial, text) else text
}

@get:PluralsRes
private val ResultSize.Unit.words: Int
    get() =
        when (this) {
            ResultSize.Unit.ALERTS -> R.plurals.assistant_chat_size_alerts
            ResultSize.Unit.OCCURRENCES -> R.plurals.assistant_chat_size_occurrences
            ResultSize.Unit.SILENCES -> R.plurals.assistant_chat_size_silences
            ResultSize.Unit.SERIES -> R.plurals.assistant_chat_size_series
            ResultSize.Unit.ROWS -> R.plurals.assistant_chat_size_rows
            ResultSize.Unit.METRICS -> R.plurals.assistant_chat_size_metrics
            ResultSize.Unit.LABELS -> R.plurals.assistant_chat_size_labels
            ResultSize.Unit.VALUES -> R.plurals.assistant_chat_size_values
            ResultSize.Unit.LINES -> R.plurals.assistant_chat_size_lines
            ResultSize.Unit.RULES -> R.plurals.assistant_chat_size_rules
            ResultSize.Unit.TARGETS -> R.plurals.assistant_chat_size_targets
            ResultSize.Unit.SERVICES -> R.plurals.assistant_chat_size_services
            ResultSize.Unit.DATA_SOURCES -> R.plurals.assistant_chat_size_data_sources
            ResultSize.Unit.DASHBOARDS -> R.plurals.assistant_chat_size_dashboards
            ResultSize.Unit.PANELS -> R.plurals.assistant_chat_size_panels
            ResultSize.Unit.ANNOTATIONS -> R.plurals.assistant_chat_size_annotations
        }

/** Null is a tool that the chat does not have. */
@get:StringRes
internal val ToolName?.title: Int
    get() =
        when (this) {
            null -> R.string.assistant_chat_tool_unknown

            ToolName.LIST_ALERTS -> R.string.assistant_chat_alerts

            ToolName.ALERT_HISTORY -> R.string.assistant_chat_tool_history

            ToolName.LIST_SILENCES -> R.string.assistant_chat_tool_silences

            ToolName.QUERY_METRICS -> R.string.assistant_chat_tool_metrics

            ToolName.FIND_METRICS -> R.string.assistant_chat_tool_find_metrics

            ToolName.QUERY_LOGS -> R.string.assistant_chat_tool_logs

            ToolName.FIND_LOG_LABELS -> R.string.assistant_chat_tool_find_labels

            ToolName.LIST_RULES -> R.string.assistant_chat_tool_rules

            ToolName.LIST_TARGETS -> R.string.assistant_chat_tool_targets

            ToolName.STACK_HEALTH -> R.string.assistant_chat_tool_health

            ToolName.FIND_DASHBOARDS -> R.string.assistant_chat_tool_dashboards

            ToolName.READ_PANEL -> R.string.assistant_chat_tool_panel

            ToolName.LIST_ANNOTATIONS -> R.string.assistant_chat_tool_annotations

            ToolName.LIST_DATA_SOURCES -> R.string.assistant_chat_tool_data_sources

            ToolName.QUERY_DATA_SOURCE -> R.string.assistant_chat_tool_free_query

            ToolName.SUGGEST_ACKNOWLEDGEMENT,
            ToolName.SUGGEST_SILENCE,
            ToolName.SUGGEST_ANNOTATION,
            ToolName.SUGGEST_STAR,
            ToolName.SUGGEST_SAVED_QUERY,
            ToolName.SUGGEST_NOTIFICATION_RULE,
            ToolName.GIVE_VERDICT,
            -> R.string.assistant_chat_tool_suggestion
        }
