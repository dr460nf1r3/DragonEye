package org.dr460nf1r3.dragoneye.core.assistant.tool

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Each tool that the assistant can have. The model always gets them in this order. */
@Serializable
public enum class ToolName(
    /** The name for the model. */
    public val text: String,
    /** The least access with which the tool runs. */
    public val access: Access = Access.READ_ONLY,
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
    LIST_DATA_SOURCES("list_data_sources", Access.FREE_QUERIES),
    QUERY_DATA_SOURCE("query_data_source", Access.FREE_QUERIES),
    SUGGEST_ACKNOWLEDGEMENT("suggest_acknowledgement", Access.SUGGEST_CHANGES),
    SUGGEST_SILENCE("suggest_silence", Access.SUGGEST_CHANGES),
    SUGGEST_ANNOTATION("suggest_annotation", Access.SUGGEST_CHANGES),
    SUGGEST_STAR("suggest_star", Access.SUGGEST_CHANGES),
    SUGGEST_SAVED_QUERY("suggest_saved_query", Access.SUGGEST_CHANGES),
    SUGGEST_NOTIFICATION_RULE("suggest_notification_rule", Access.SUGGEST_CHANGES),

    /** Only in the chat of an investigation. It is no source, so the chat has no step for it. */
    GIVE_VERDICT("give_verdict"),
    ;

    /** The tool changes nothing. It shows a suggestion that only the user can confirm. */
    public val isSuggestion: Boolean
        get() = access == Access.SUGGEST_CHANGES
}

/**
 * False if the profile does not have the service that the tool needs. The model then does not get the tool. The verdict
 * is for no profile, because an investigation adds it by itself.
 */
internal fun ToolName.isAvailable(profile: Profile): Boolean =
    when (this) {
        ToolName.LIST_ALERTS,
        ToolName.LIST_SILENCES,
        ToolName.SUGGEST_ACKNOWLEDGEMENT,
        ToolName.SUGGEST_SILENCE,
        -> profile.alertmanagerUid != null

        ToolName.GIVE_VERDICT -> false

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
        ToolName.LIST_DATA_SOURCES,
        ToolName.QUERY_DATA_SOURCE,
        ToolName.SUGGEST_ANNOTATION,
        ToolName.SUGGEST_STAR,
        ToolName.SUGGEST_SAVED_QUERY,
        ToolName.SUGGEST_NOTIFICATION_RULE,
        -> true
    }
