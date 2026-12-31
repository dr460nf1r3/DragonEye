package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner

/** The [owners] of all profiles. The alert list [isShared] by them while it shows all profiles together. */
@Immutable
data class AllOwners(
    val owners: List<ScreenOwner>,
    val isShared: Boolean,
)
