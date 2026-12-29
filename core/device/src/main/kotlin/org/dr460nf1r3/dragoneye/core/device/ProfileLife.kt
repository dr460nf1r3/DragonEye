package org.dr460nf1r3.dragoneye.core.device

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** What the files must know about the session of a profile, and whom they tell about the end of a profile. */
internal data class ProfileLife(
    /** The login name, or null without a session. */
    val userOf: (ProfileId) -> Flow<String?>,
    val data: AllProfileData,
)
