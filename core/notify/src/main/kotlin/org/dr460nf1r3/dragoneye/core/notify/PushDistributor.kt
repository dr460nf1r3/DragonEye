package org.dr460nf1r3.dragoneye.core.notify

/** An app such as ntfy, with the [name] that the user knows. */
public data class PushDistributor(
    val packageName: String,
    val name: String,
)
