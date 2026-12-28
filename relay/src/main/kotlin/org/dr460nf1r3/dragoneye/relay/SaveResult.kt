package org.dr460nf1r3.dragoneye.relay

/** Why the relay keeps a device or refuses it. */
enum class SaveResult {
    SAVED,

    /** The ID belongs to a device of another user. */
    FOREIGN,
    USER_IS_FULL,
    RELAY_IS_FULL,

    /** The operator removed the user since the start of the request. */
    NO_USER,
}
