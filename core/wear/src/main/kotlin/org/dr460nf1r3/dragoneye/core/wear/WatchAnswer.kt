package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import java.time.Instant

/** The end of a [WatchRequest], without a text of the server. */
@Serializable
public sealed interface WatchAnswer {
    /** The phone read the alerts and wrote the new data item. */
    @Serializable
    @SerialName("refreshed")
    public data class Refreshed(
        /**
         * Data from this time on has the end of the action of [WatchRequest.Refresh]. Without an action it is the time
         * of the new data. Null if the phone does not know it.
         */
        @SerialName("readAt")
        @Serializable(InstantSerializer::class)
        val validFrom: Instant? = null,
    ) : WatchAnswer

    @Serializable
    @SerialName("silenced")
    public data object Silenced : WatchAnswer

    /** The silence of the action is over. */
    @Serializable
    @SerialName("taken-back")
    public data object TakenBack : WatchAnswer

    /** The time of the undo is over, or the phone knows no silence of the action. A silence that exists stays. */
    @Serializable
    @SerialName("too-late")
    public data object TooLate : WatchAnswer

    /** The alert needs no action. */
    @Serializable
    @SerialName("nothing-to-do")
    public data class NothingToDo(
        val reason: NoNeed,
    ) : WatchAnswer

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

    /** The server answered, but the phone could not give its alerts to the watch. */
    @Serializable
    @SerialName("not-written")
    public data object NotWritten : WatchAnswer

    /**
     * The change left the phone and nobody knows its end, so Alertmanager can have it. This is also the end of an undo.
     * The watch must not offer the same again, and the next data item shows the truth.
     */
    @Serializable
    @SerialName("unknown")
    public data object Unknown : WatchAnswer
}
