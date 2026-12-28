package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.ReadProblem

/** The end of a [WatchRequest], without a text of the server. */
@Serializable
public sealed interface WatchAnswer {
    /** The phone read the alerts, and the new data item is on its way. */
    @Serializable
    @SerialName("refreshed")
    public data object Refreshed : WatchAnswer

    @Serializable
    @SerialName("silenced")
    public data object Silenced : WatchAnswer

    /** The user stopped the action, and nothing changed. */
    @Serializable
    @SerialName("taken-back")
    public data object TakenBack : WatchAnswer

    /** The undo came after the change. */
    @Serializable
    @SerialName("too-late")
    public data object TooLate : WatchAnswer

    /** The alert ended or is silenced already. */
    @Serializable
    @SerialName("nothing-to-do")
    public data object NothingToDo : WatchAnswer

    /** The silence would match more alerts than the profile permits without a confirmation. */
    @Serializable
    @SerialName("confirm-on-phone")
    public data object ConfirmOnPhone : WatchAnswer

    @Serializable
    @SerialName("refused")
    public data class Refused(
        val refusal: Refusal,
    ) : WatchAnswer

    @Serializable
    @SerialName("failed")
    public data class Failed(
        val problem: ReadProblem,
    ) : WatchAnswer

    /** Alertmanager did not answer in time, so the silence can exist. */
    @Serializable
    @SerialName("unknown")
    public data object Unknown : WatchAnswer
}
