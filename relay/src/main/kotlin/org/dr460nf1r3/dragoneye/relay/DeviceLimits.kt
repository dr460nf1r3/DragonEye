package org.dr460nf1r3.dragoneye.relay

/** The relay refuses a new device above a limit, because each one costs memory and a message for each webhook. */
data class DeviceLimits(
    /** For all users together. */
    val relay: Int = DEFAULT_OF_RELAY,
    /** For a user without an own limit. */
    val user: Int = DEFAULT_OF_USER,
) {
    companion object {
        const val DEFAULT_OF_RELAY: Int = 100
        const val DEFAULT_OF_USER: Int = 10

        /** The highest value of each limit. */
        const val MOST: Int = 1_000
    }
}

/** All phones with the shared token are one user, so it only has the limit of the relay. */
fun DeviceLimits.limitOf(user: RelayUser): Int =
    user.limits.maxDevices ?: if (user.login == RelayUser.Login.SHARED) relay else this.user
