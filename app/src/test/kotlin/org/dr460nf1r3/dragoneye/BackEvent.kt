package org.dr460nf1r3.dragoneye

import androidx.activity.BackEventCompat

/** A finger that comes from the left edge of the screen. */
internal fun backEvent(progress: Float) =
    BackEventCompat(touchX = 0f, touchY = 0f, progress = progress, swipeEdge = BackEventCompat.EDGE_LEFT)
