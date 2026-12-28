package org.dr460nf1r3.dragoneye.feature.settings.update

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.update.StartCard
import java.time.Instant

@Immutable
data class UpdatesState(
    val installed: String,
    val isOn: Boolean = false,
    /** The last check that succeeded. */
    val checkedAt: Instant? = null,
    val notice: UpdateNotice? = null,
    val card: StartCard? = null,
    /** The APK for the watch with the installed version, or null if no watch has the app. */
    val ownWatchFile: String? = null,
    val progress: UpdateProgress = UpdateProgress(),
)
