package org.dr460nf1r3.dragoneye.testing.screens

import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedDispatcher
import androidx.annotation.VisibleForTesting

/** The gesture for back, in the parts in which Android reports it. */
@VisibleForTesting
class BackGesture(
    private val dispatcher: OnBackPressedDispatcher,
) {
    fun startTo(progress: Float) {
        dispatcher.dispatchOnBackStarted(eventOf(progress = 0f))
        dispatcher.dispatchOnBackProgressed(eventOf(progress))
    }

    fun finish() {
        dispatcher.onBackPressed()
    }

    fun cancel() {
        dispatcher.dispatchOnBackCancelled()
    }

    private fun eventOf(progress: Float) =
        BackEventCompat(touchX = 0f, touchY = 0f, progress = progress, swipeEdge = BackEventCompat.EDGE_LEFT)
}
