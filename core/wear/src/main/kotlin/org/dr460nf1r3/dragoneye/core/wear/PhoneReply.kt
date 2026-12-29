package org.dr460nf1r3.dragoneye.core.wear

/** What the watch gets for a [WatchRequest]. */
public sealed interface PhoneReply {
    public data class Answered(
        val answer: WatchAnswer,
    ) : PhoneReply

    /** No connected phone has the app. */
    public data object NoPhone : PhoneReply

    /** The connection ended or the phone was too slow. An action can still run on the phone. */
    public data object NoAnswer : PhoneReply

    public data object UpdateWatch : PhoneReply

    public data object UpdatePhone : PhoneReply

    public companion object {
        public fun from(bytes: ByteArray): PhoneReply =
            when (val answer = WatchFormat.decode(WatchAnswer.serializer(), bytes)) {
                is Decoded.Content -> Answered(answer.value)
                Decoded.FromNewerApp -> UpdateWatch
                Decoded.FromOlderApp -> UpdatePhone
                Decoded.Broken -> NoAnswer
            }
    }
}
