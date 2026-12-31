package org.dr460nf1r3.dragoneye.core.assistant.tool

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Each tool that the assistant can have. The model always gets them in this order. */
@Serializable
public enum class ToolName(
    /** The name for the model. */
    public val text: String,
) {
    LIST_ALERTS("list_alerts"),
    ALERT_HISTORY("alert_history"),
    LIST_SILENCES("list_silences"),
    QUERY_METRICS("query_metrics"),
    FIND_METRICS("find_metrics"),
    QUERY_LOGS("query_logs"),
    FIND_LOG_LABELS("find_log_labels"),
    LIST_RULES("list_rules"),
    LIST_TARGETS("list_targets"),
    STACK_HEALTH("stack_health"),
    FIND_DASHBOARDS("find_dashboards"),
    READ_PANEL("read_panel"),
    LIST_ANNOTATIONS("list_annotations"),
    SUGGEST_ACKNOWLEDGEMENT("suggest_acknowledgement"),
    SUGGEST_SILENCE("suggest_silence"),
    SUGGEST_ANNOTATION("suggest_annotation"),
    SUGGEST_STAR("suggest_star"),
    SUGGEST_SAVED_QUERY("suggest_saved_query"),
    SUGGEST_NOTIFICATION_RULE("suggest_notification_rule"),
    ;

    /** The tool changes nothing. It shows a suggestion that only the user can confirm. */
    public val isSuggestion: Boolean
        get() = this >= SUGGEST_ACKNOWLEDGEMENT
}

/** False if the profile does not have the service that the tool needs. The model then does not get the tool. */
internal fun ToolName.isAvailable(profile: Profile): Boolean =
    when (this) {
        ToolName.LIST_ALERTS,
        ToolName.LIST_SILENCES,
        ToolName.SUGGEST_ACKNOWLEDGEMENT,
        ToolName.SUGGEST_SILENCE,
        -> profile.alertmanagerUid != null

        ToolName.ALERT_HISTORY -> profile.relayUrl != null

        ToolName.QUERY_LOGS, ToolName.FIND_LOG_LABELS -> profile.lokiUid != null

        ToolName.QUERY_METRICS,
        ToolName.FIND_METRICS,
        ToolName.LIST_RULES,
        ToolName.LIST_TARGETS,
        ToolName.STACK_HEALTH,
        ToolName.FIND_DASHBOARDS,
        ToolName.READ_PANEL,
        ToolName.LIST_ANNOTATIONS,
        ToolName.SUGGEST_ANNOTATION,
        ToolName.SUGGEST_STAR,
        ToolName.SUGGEST_SAVED_QUERY,
        ToolName.SUGGEST_NOTIFICATION_RULE,
        -> true
    }
