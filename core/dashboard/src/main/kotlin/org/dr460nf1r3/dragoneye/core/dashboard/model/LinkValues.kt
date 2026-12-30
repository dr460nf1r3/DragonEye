package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** What the dashboard gives for the references in a link, for example for `${job}`. The key is the whole reference. */
@Serializable
public data class LinkValues(
    val title: Map<String, String> = emptyMap(),
    val url: Map<String, String> = emptyMap(),
)
