package org.dr460nf1r3.dragoneye.core.ui.feed

import kotlinx.coroutines.flow.SharingStarted

/** Keeps the state of a screen for 5 seconds after it is away, because a screen that rotates must not load again. */
public val KEEP_FOR_ROTATION: SharingStarted = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000)
