package org.dr460nf1r3.dragoneye.core.wear

public sealed interface PhoneAnswer {
    public data class Written(
        val proof: SyncProof,
    ) : PhoneAnswer

    /** No connected phone has the app. */
    public data object NoPhone : PhoneAnswer

    /** The [code] is the one of Google Play services, or null if the phone answered with something unknown. */
    public data class Failed(
        val code: Int?,
    ) : PhoneAnswer

    public companion object {
        /** The [content] is empty if the phone could not write. */
        public fun from(content: ByteArray): PhoneAnswer =
            SyncProof.decode(content)?.let(::Written) ?: Failed(code = null)
    }
}
