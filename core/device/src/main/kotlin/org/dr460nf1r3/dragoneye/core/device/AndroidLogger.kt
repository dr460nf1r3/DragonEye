package org.dr460nf1r3.dragoneye.core.device

import android.util.Log
import org.dr460nf1r3.dragoneye.core.model.Logger

internal object AndroidLogger : Logger {
    private const val TAG = "DragonEye"

    override fun info(message: String) {
        Log.i(TAG, message)
    }

    override fun warn(
        message: String,
        cause: Throwable?,
    ) {
        Log.w(TAG, message, cause)
    }
}
