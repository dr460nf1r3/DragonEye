package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.DateTimeException
import java.time.Instant

/** Shows on the watch that the phone wrote something new. The alerts take its place in the data item later. */
@Serializable
public data class SyncProof(
    /** How often the phone wrote, so the watch shows a change also within one second. */
    val count: Int,
    @Serializable(InstantSerializer::class) val writtenAt: Instant,
) {
    public fun toBytes(): ByteArray = Json.encodeToString(this).encodeToByteArray()

    public companion object {
        /** The manifest of `wear:phone` repeats [REQUEST_PATH], because Android reads its filter without the app. */
        public const val ITEM_PATH: String = "/proof"
        public const val REQUEST_PATH: String = "/proof/request"

        /** Null for the content of another version. */
        public fun decode(content: ByteArray): SyncProof? =
            try {
                Json.decodeFromString<SyncProof>(content.decodeToString())
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: DateTimeException) {
                null
            }
    }
}
