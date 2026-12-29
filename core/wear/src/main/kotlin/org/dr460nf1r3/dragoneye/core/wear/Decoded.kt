package org.dr460nf1r3.dragoneye.core.wear

/** What the bytes of the other device are. */
internal sealed interface Decoded<out T> {
    data class Content<T>(
        val value: T,
    ) : Decoded<T>

    /** The app of this device is too old. */
    data object FromNewerApp : Decoded<Nothing>

    /** The app of the other device is too old. */
    data object FromOlderApp : Decoded<Nothing>

    data object Broken : Decoded<Nothing>
}
