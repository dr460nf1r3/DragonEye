package org.dr460nf1r3.dragoneye.feature.assistant.setup

/** What the page does or asks after the user left the form. */
internal sealed interface ConnectStep {
    data object Checking : ConnectStep

    /** Android blocks the [host] until the user grants the permission for the local network. */
    data class AskLocalNetwork(
        val host: String,
    ) : ConnectStep

    /** The connection works, and the user must know what the [server] gets. */
    data class Warning(
        val server: String,
    ) : ConnectStep
}
