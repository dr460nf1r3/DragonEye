package org.dr460nf1r3.dragoneye.feature.settings.login

/** What the user typed to sign in. The text never appears in a log line or in the message of a failed test. */
sealed interface Credentials {
    data class UserPassword(
        val userName: String,
        val password: String,
    ) : Credentials {
        override fun toString(): String = "UserPassword"
    }

    data class ServiceAccountToken(
        val token: String,
    ) : Credentials {
        override fun toString(): String = "ServiceAccountToken"
    }
}
