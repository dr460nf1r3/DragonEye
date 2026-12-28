package org.dr460nf1r3.dragoneye.core.update

public enum class CheckFailure {
    UNREACHABLE,

    /** GitHub counts the requests of an address, which can have other users too. */
    LIMIT_REACHED,
    NO_RELEASE,

    /** The answer is not what the API promises. */
    UNREADABLE,
}
