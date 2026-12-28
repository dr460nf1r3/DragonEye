package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId

// The scheme, the empty text between the two slashes, and the host.
private const val START = 3
private val PROFILE = Regex("""[\w-]{1,64}""")
private val FINGERPRINT = Regex("""[0-9a-f]{16}""")

/** Alertmanager writes a number of 64 bits, and the watch could send something else. */
internal val Fingerprint.isValid: Boolean get() = FINGERPRINT.matches(value)

/**
 * What "Open on phone" shows. Wear OS removes the extras of an intent, so all of it is in a URI. Each app and each web
 * page can open this URI, so it may only open a screen.
 */
public data class PhoneTarget(
    val profile: ProfileId,
    /** Null for the list of the alerts. */
    val alert: Fingerprint?,
) {
    public fun toUri(): String = listOfNotNull("$SCHEME://$HOST", profile.value, alert?.value).joinToString("/")

    public companion object {
        /** Not the one of the login redirect. The manifest of `app` repeats both. */
        public const val SCHEME: String = "org.dr460nf1r3.dragoneye.watch"
        public const val HOST: String = "alerts"

        /** Null for each other text. */
        public fun parse(uri: String): PhoneTarget? {
            val parts = uri.split("/").takeIf { uri.startsWith("$SCHEME://$HOST/") }?.drop(START)
            val profile = parts?.run { first().takeIf(PROFILE::matches) }?.let(::ProfileId)
            val alert = parts?.getOrNull(1)?.let(::Fingerprint)
            return when {
                profile == null || parts.size > 2 -> null
                alert?.isValid == false -> null
                else -> PhoneTarget(profile, alert)
            }
        }
    }
}
