package org.dr460nf1r3.dragoneye.core.assistant.connection

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity

/** Which new alerts the assistant investigates by itself. */
@Serializable
public data class InvestigationChoice(
    val isOn: Boolean = false,
    /** The least severity. [AlertSeverity.OTHER] is each alert, also one without a severity. */
    val from: AlertSeverity = AlertSeverity.WARNING,
    /** More alerts in one hour get no verdict, because each one costs tokens. */
    val mostInOneHour: Int = 5,
) {
    public companion object {
        /** What the user can choose. */
        public val SEVERITIES: List<AlertSeverity> =
            listOf(AlertSeverity.CRITICAL, AlertSeverity.WARNING, AlertSeverity.OTHER)

        public val LIMITS: List<Int> = listOf(3, 5, 10)
    }
}
