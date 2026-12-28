package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.serialization.Serializable

@Serializable
internal data class StoredAppLock(
    val isEnabled: Boolean,
)
