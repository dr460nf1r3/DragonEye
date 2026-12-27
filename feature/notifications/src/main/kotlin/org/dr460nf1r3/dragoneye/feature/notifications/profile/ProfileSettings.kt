package org.dr460nf1r3.dragoneye.feature.notifications.profile

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.PushWay

/** The notifications of the active profile. */
@Immutable
internal data class ProfileSettings(
    val name: String,
    val hasRelay: Boolean,
    val status: PushStatus,
    val choice: PushChoice,
    /** The push services that this version of the app has. */
    val ways: Set<PushWay>,
    val distributors: Distributors,
    val pollingMinutes: Int,
    val receivers: Receivers,
    /** Empty is all of them. */
    val chosenReceivers: Set<String>,
)
