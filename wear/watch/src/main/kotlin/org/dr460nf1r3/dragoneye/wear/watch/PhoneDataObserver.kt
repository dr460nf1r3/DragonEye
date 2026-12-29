package org.dr460nf1r3.dragoneye.wear.watch

/** Draws what the phone wrote outside of the app. The watch app does not build without one in the set. */
fun interface PhoneDataObserver {
    /** The data is new or gone. The app of the watch can be closed. */
    fun onPhoneData()
}
