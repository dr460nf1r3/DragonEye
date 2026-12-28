package org.dr460nf1r3.dragoneye.core.alerts

/** The label with the name of the rule. */
public const val NAME_LABEL: String = "alertname"

/** The label that [AlertSeverity] reads. */
public const val SEVERITY_LABEL: String = "severity"

private val SUMMARIES = listOf("summary", "description", "message")

/** What an alert says about itself, now or in the history. */
public interface DescribedAlert {
    public val labels: Map<String, String>
    public val annotations: Map<String, String>

    /** Null if the alert has no name, which Alertmanager permits. */
    public val name: String?
        get() = labels[NAME_LABEL]?.ifEmpty { null }

    /** The text that the author of the rule wrote for people. */
    public val summary: String?
        get() = SUMMARIES.firstNotNullOfOrNull { annotations[it]?.ifEmpty { null } }

    public val severity: AlertSeverity
        get() = AlertSeverity.named(labels[SEVERITY_LABEL])
}
