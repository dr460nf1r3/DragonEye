package org.dr460nf1r3.dragoneye.push.fcm

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.FcmApp

/** The one Firebase project of this installation and the [profiles] that use it. */
@Serializable
internal data class FcmRegistration(
    val app: FcmApp,
    val profiles: Set<ProfileId>,
)
