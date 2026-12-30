package org.dr460nf1r3.dragoneye.core.device.backup

import kotlinx.serialization.Serializable

/** Whether the phone keeps the last answers of the servers. */
@Serializable
internal data class OfflineSwitch(
    val isOn: Boolean,
)
