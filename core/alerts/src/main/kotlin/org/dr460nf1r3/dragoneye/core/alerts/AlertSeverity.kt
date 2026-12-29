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

    public companion object {
        /** The severity that has the [name] as the value of its label. */
        public fun named(name: String?): AlertSeverity = entries.find { name?.lowercase() in it.names } ?: OTHER
    }
}
