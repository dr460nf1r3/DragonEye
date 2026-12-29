package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.NetworkLink
import kotlin.time.Duration.Companion.seconds

// Android reports a network a moment before it carries data.
private val SETTLE = 1.seconds

/** Waits until the phone has another network than [link], which is the moment for one more attempt after an outage. */
public suspend fun DeviceNetwork.awaitOtherThan(link: NetworkLink) {
    this.link.first { it != link }
    delay(SETTLE)
}
