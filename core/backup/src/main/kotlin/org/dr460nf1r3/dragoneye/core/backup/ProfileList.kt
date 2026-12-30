package org.dr460nf1r3.dragoneye.core.backup

import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

public data class ProfileList(
    val profiles: List<Profile>,
    val active: ProfileId?,
)
