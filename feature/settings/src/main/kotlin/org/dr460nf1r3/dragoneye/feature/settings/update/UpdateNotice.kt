package org.dr460nf1r3.dragoneye.feature.settings.update

import androidx.compose.runtime.Immutable

/** The version that is newer than the installed one. */
@Immutable
data class UpdateNotice(
    val version: String,
    /** The APK of this flavor on the release page. */
    val file: String,
    val changes: Changes,
    /** Null if no watch has the app. */
    val watchFile: String? = null,
)
