package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint

/** Which alerts a refresh can show as new. An alert that is not in it stays hidden, unless the user already saw it. */
@Serializable
public sealed interface RefreshScope {
    /** The polling uses it, and so does the app when it does not know what it missed. */
    @Serializable
    @SerialName("everything")
    public data class Everything(
        /** True if a relay said that there are new alerts, so the user must learn of them also after a failure. */
        val isAnnounced: Boolean = false,
    ) : RefreshScope

    /** Empty if nothing is new, for example after the user silenced an alert. */
    @Serializable
    @SerialName("alerts")
    public data class Alerts(
        val fingerprints: Set<Fingerprint>,
    ) : RefreshScope

    /** The form for the work that waits for a network. */
    public fun toJson(): String = Json.encodeToString(serializer(), this)

    public companion object {
        /** The work and the state of a profile must stay small, so too many [alerts] for one message are everything. */
        public fun naming(alerts: Set<Fingerprint>): RefreshScope =
            if (alerts.size > PushMessage.MAX_ALERTS) Everything() else Alerts(alerts)

        /** A text that nobody can read must not hide an alert, so it is everything. */
        public fun parse(text: String): RefreshScope =
            try {
                Json.decodeFromString(serializer(), text)
            } catch (_: IllegalArgumentException) {
                Everything()
            }
    }
}

internal fun RefreshScope.withoutNames(): RefreshScope =
    if (this is RefreshScope.Alerts && fingerprints.isEmpty()) this else RefreshScope.Everything()

internal operator fun RefreshScope.contains(alert: Fingerprint): Boolean =
    when (this) {
        is RefreshScope.Everything -> true
        is RefreshScope.Alerts -> alert in fingerprints
    }

internal operator fun RefreshScope.plus(other: RefreshScope): RefreshScope =
    if (this is RefreshScope.Alerts && other is RefreshScope.Alerts) {
        RefreshScope.Alerts(fingerprints + other.fingerprints)
    } else {
        RefreshScope.Everything()
    }
