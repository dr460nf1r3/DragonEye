package org.dr460nf1r3.dragoneye.feature.notifications

/** The app implements it with `PushRegistrar.sync`. */
fun interface PushSettingsListener {
    /**
     * The user changed what a registration depends on, and the change is saved. It must return at once and do its work
     * in a scope of the app, because the user can leave the screen.
     */
    fun onChanged()
}
