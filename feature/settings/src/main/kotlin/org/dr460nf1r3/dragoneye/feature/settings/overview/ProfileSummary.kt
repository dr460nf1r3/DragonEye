package org.dr460nf1r3.dragoneye.feature.settings.overview

import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.ProfileId

data class ProfileSummary(
    val id: ProfileId,
    val name: String,
    val isActive: Boolean,
    val session: SessionState,
)
