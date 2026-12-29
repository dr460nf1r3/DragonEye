package org.dr460nf1r3.dragoneye.feature.settings.relay

import org.dr460nf1r3.dragoneye.core.alerts.RelayAccount

/**
 * What the app knows about the relay of the form. It has all facts about the token, but never the token itself. Only
 * [Kept] and [RelayProblem.Failed] permit a save without a new token to use the saved one.
 */
sealed interface RelayState {
    data object NoToken : RelayState

    /** The [account] is the owner of the saved token. It is null until the relay answers. */
    data class Kept(
        val account: RelayAccount? = null,
    ) : RelayState
}
