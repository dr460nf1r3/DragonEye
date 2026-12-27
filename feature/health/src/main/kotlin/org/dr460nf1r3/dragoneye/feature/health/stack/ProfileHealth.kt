package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.health.StackHealth

/** Each part of the [health] has its own error, so the reading of the whole stack never fails. */
@Immutable
internal data class ProfileHealth(
    val profile: String,
    val health: StackHealth,
)
