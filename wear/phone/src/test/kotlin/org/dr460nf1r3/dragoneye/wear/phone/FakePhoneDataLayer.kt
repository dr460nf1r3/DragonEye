package org.dr460nf1r3.dragoneye.wear.phone

import org.dr460nf1r3.dragoneye.core.wear.SyncProof

internal class FakePhoneDataLayer : PhoneDataLayer {
    var isAvailable = true
    val items = mutableListOf<Pair<String, SyncProof?>>()

    override suspend fun put(
        path: String,
        content: ByteArray,
    ): Boolean {
        if (isAvailable) items += path to SyncProof.decode(content)
        return isAvailable
    }
}
