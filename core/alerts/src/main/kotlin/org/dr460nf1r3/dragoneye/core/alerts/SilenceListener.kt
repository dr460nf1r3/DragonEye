package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** Learns of each silence that the app created, changed or ended. Alertmanager tells nobody about it. */
public fun interface SilenceListener {
    /** The server has the change, or can have it if its answer was lost. The user waits, so this must return soon. */
    public suspend fun onChanged(profile: ProfileId)
}
