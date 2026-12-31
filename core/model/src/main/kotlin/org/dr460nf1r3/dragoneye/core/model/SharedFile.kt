package org.dr460nf1r3.dragoneye.core.model

import java.io.OutputStream

/** What another app gets. [write] can take long, so it never runs on the main thread. */
public data class SharedFile(
    val name: String,
    val write: (OutputStream) -> Unit,
)
