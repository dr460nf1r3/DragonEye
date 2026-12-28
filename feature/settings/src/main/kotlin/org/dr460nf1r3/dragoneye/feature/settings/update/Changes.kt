package org.dr460nf1r3.dragoneye.feature.settings.update

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.ui.address.ReleasePage
import org.dr460nf1r3.dragoneye.core.update.ChangelogLine

@Immutable
data class Changes(
    val version: String,
    val lines: List<ChangelogLine>,
    /** The release page that the text is from. It is null for the text in the APK. */
    val page: ReleasePage?,
    val hasVersionsBetween: Boolean,
)
