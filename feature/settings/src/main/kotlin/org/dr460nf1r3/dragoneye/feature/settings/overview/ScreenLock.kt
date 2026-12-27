package org.dr460nf1r3.dragoneye.feature.settings.overview

/** The PIN, the pattern or the password of the phone. */
fun interface ScreenLock {
    fun isSet(): Boolean
}
