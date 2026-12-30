package org.dr460nf1r3.dragoneye.core.device.backup

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.kept.RefreshInterval

internal fun ProfileOffline.choices(): OfflineChoices =
    OfflineChoices(interval = interval, isUnmeteredOnly = isUnmeteredOnly, isChargingOnly = isChargingOnly)

/** What the user chose about the refresh in the background. The last run belongs to one phone. */
@Serializable
internal data class OfflineChoices(
    val interval: RefreshInterval?,
    val isUnmeteredOnly: Boolean,
    val isChargingOnly: Boolean,
) {
    fun toState(): ProfileOffline =
        ProfileOffline(interval = interval, isUnmeteredOnly = isUnmeteredOnly, isChargingOnly = isChargingOnly)
}
