package org.dr460nf1r3.dragoneye.core.alerts

/** The meaning of the label `severity`, from the worst to the least. [OTHER] is a missing or unknown value. */
public enum class AlertSeverity(
    private vararg val names: String,
) {
    CRITICAL("critical", "page", "error"),
    WARNING("warning"),
    INFO("info"),
    OTHER,
    ;

    internal companion object {
        fun find(labels: Map<String, String>): AlertSeverity {
            val name = labels[SEVERITY_LABEL]?.lowercase()
            return entries.find { name in it.names } ?: OTHER
        }
    }
}
