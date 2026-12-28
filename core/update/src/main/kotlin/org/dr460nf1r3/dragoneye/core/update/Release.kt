package org.dr460nf1r3.dragoneye.core.update

import kotlinx.serialization.Serializable

/** A release of the app. Anybody could have written the [changes], so [changelogLines] reads them. */
@Serializable
public data class Release(
    val version: ReleaseVersion,
    val changes: String,
)
